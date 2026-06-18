# Customers List — MVI Architecture

Android приложение: список клиентов с добавлением и удалением.  
Реализует паттерн **MVI (Model-View-Intent)** на основе примера из лекции 6.

---

## Что умеет приложение

- Показывает список клиентов (имя + email)
- Добавляет клиента через диалог (FAB → имя + email → Add)
- Удаляет клиента кнопкой в строке списка
- Показывает Toast при добавлении / удалении
- Показывает заглушку "No customers yet" когда список пуст
- Показывает ProgressBar во время загрузки

---

## Структура проекта

```
app/src/main/java/com/example/customerslist/
│
├── CustomersApplication.kt          # Application — корень ручного DI
│
├── data/
│   ├── Customer.kt                  # Модель данных (data class)
│   ├── CustomerRepository.kt        # Интерфейс репозитория
│   └── InMemoryCustomerRepository.kt# Реализация: хранение в памяти
│
├── domain/
│   └── CustomerInteractor.kt        # Бизнес-логика: load / add / delete
│
├── di/
│   └── AppContainer.kt              # Ручной DI-контейнер
│
└── presentation/
    ├── CustomersContract.kt         # MVI-контракт: Intent, State, Effect
    ├── CustomersReducer.kt          # Чистые функции: old state → new state
    ├── CustomersViewModel.kt        # Обрабатывает Intent, обновляет State
    ├── CustomersViewModelFactory.kt # Фабрика для ViewModelProvider
    ├── CustomersAdapter.kt          # RecyclerView адаптер (ListAdapter)
    └── MainActivity.kt              # View: отправляет Intent, рендерит State
```

---

## Архитектура MVI

### Почему MVI

MVI — это однонаправленный поток данных:

```
User Action → Intent → ViewModel → State → UI render
                                 ↘ Effect → одноразовое событие (Toast)
```

Главное преимущество: **UI — это чистая функция от State**.  
`render(state)` вызывается каждый раз при изменении State, и UI всегда отражает текущее состояние — без ручного управления видимостью в разных местах.

---

### Три кита MVI-контракта (`CustomersContract.kt`)

#### Intent — что хочет сделать пользователь или система

```kotlin
sealed interface Intent {
    data object Load : Intent                                  // загрузить список при старте
    data class AddCustomer(val name: String, val email: String) : Intent
    data class DeleteCustomer(val id: Long) : Intent
}
```

`sealed interface` гарантирует, что `when` в ViewModel покрывает все случаи.  
`data object` / `data class` дают автоматический `equals` и `toString` — удобно для отладки.

#### State — единственный источник правды для UI

```kotlin
data class State(
    val customers: List<Customer> = emptyList(),
    val isLoading: Boolean = false,
    val isEmpty: Boolean = false
)
```

`data class` с дефолтными значениями — можно создать начальное состояние одной строкой `State()`.  
`.copy(...)` в Reducer создаёт новый объект, не мутируя старый. Это важно для Coroutines StateFlow.

#### Effect — одноразовое событие, которое не хранится в State

```kotlin
sealed interface Effect {
    data class ShowMessage(val text: String) : Effect
}
```

Toast не должен пересоздаваться при каждом `render`. Поэтому его доставляем через `SharedFlow`, а не через `State`. SharedFlow не хранит последнее значение — подписчик получит только то, что было отправлено после его подписки.

---

### Reducer (`CustomersReducer.kt`)

```kotlin
object CustomersReducer {
    fun loading(previous: State): State =
        previous.copy(isLoading = true)

    fun customersLoaded(previous: State, customers: List<Customer>): State =
        previous.copy(customers = customers, isLoading = false, isEmpty = customers.isEmpty())
}
```

**Чистые функции**: нет побочных эффектов, нет зависимостей от Android, нет корутин.  
Принимают старый State + данные, возвращают новый State.  
Легко тестируются юнит-тестами без моков.

---

### ViewModel (`CustomersViewModel.kt`)

```kotlin
private val intents = Channel<Intent>(Channel.UNLIMITED)
```

`Channel` — очередь интентов. Даже если пользователь нажал кнопку несколько раз подряд, все интенты встанут в очередь и обработаются последовательно. Это исключает состояние гонки (race condition).

```kotlin
private val _state = MutableStateFlow(State())
val state: StateFlow<State> = _state.asStateFlow()
```

`StateFlow` — горячий поток с одним текущим значением. Activity подпишется и сразу получит последний State. При повороте экрана ViewModel выживает — Activity пересоздаётся, переподписывается и сразу видит актуальное состояние.

```kotlin
private val _effect = MutableSharedFlow<Effect>()
val effect: SharedFlow<Effect> = _effect.asSharedFlow()
```

`SharedFlow` без `replay` — одноразовые события. Не кешируется при переподписке.

```kotlin
init {
    viewModelScope.launch {
        intents.receiveAsFlow().collect(::handleIntent)
    }
    accept(Intent.Load)
}
```

В `init` запускается один корутин, который последовательно забирает интенты из очереди и обрабатывает. `Intent.Load` отправляется сразу — чтобы загрузить данные при первом открытии.

---

### MainActivity (`MainActivity.kt`)

Activity выполняет только три обязанности:

1. **Отправить Intent** при действии пользователя:
```kotlin
binding.fabAdd.setOnClickListener { showAddDialog() }
// внутри диалога:
viewModel.accept(Intent.AddCustomer(name, email))
```

2. **Рендерить State**:
```kotlin
private fun render(state: State) = with(binding) {
    progress.visibility = if (state.isLoading) View.VISIBLE else View.GONE
    textEmpty.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
    recyclerCustomers.visibility = if (state.isEmpty || state.isLoading) View.GONE else View.VISIBLE
    adapter.submitList(state.customers)
}
```

3. **Обработать Effect**:
```kotlin
private fun handleEffect(effect: Effect) {
    when (effect) {
        is Effect.ShowMessage -> Toast.makeText(this, effect.text, Toast.LENGTH_SHORT).show()
    }
}
```

Подписка через `repeatOnLifecycle(Lifecycle.State.STARTED)` — корутины автоматически останавливаются, когда Activity уходит в фон, и возобновляются при возврате. Это защищает от утечек памяти и ненужных обновлений.

---

### Dependency Injection (`AppContainer` + `CustomersApplication`)

Ручной DI без Hilt/Dagger:

```kotlin
class AppContainer {
    private val customerRepository: CustomerRepository = InMemoryCustomerRepository()
    private val customerInteractor = CustomerInteractor(customerRepository)
    val customersViewModelFactory = CustomersViewModelFactory(customerInteractor)
}

class CustomersApplication : Application() {
    val appContainer: AppContainer by lazy { AppContainer() }
}
```

`Application` живёт столько же, сколько процесс. `AppContainer` создаётся один раз (`by lazy`) и отдаёт уже готовые зависимости. Activity не знает, как создаётся репозиторий — она просит фабрику у `AppContainer`.

Чтобы заменить `InMemoryCustomerRepository` на, например, Room — нужно изменить одну строку в `AppContainer`. Activity и ViewModel не затрагиваются.

---

### Слои и зависимости

```
presentation  →  domain  →  data
    ↓               ↓
  знает о        знает о
  domain         data (интерфейс)
```

- `presentation` не знает про `data` напрямую — только про `domain`
- `domain` зависит от интерфейса `CustomerRepository`, а не от конкретного класса
- `data` содержит и модель (`Customer`), и реализацию репозитория

---

## Как собрать и запустить

1. Открыть папку проекта в Android Studio (File → Open)
2. Дождаться синхронизации Gradle
3. Подключить устройство или запустить эмулятор (API 23+)
4. Run → Run 'app'

Или через терминал:
```bash
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## Зависимости

| Библиотека | Версия | Зачем |
|---|---|---|
| androidx.core:core-ktx | 1.17.0 | Kotlin-расширения для Android API |
| androidx.appcompat | 1.7.1 | AppCompatActivity, AlertDialog |
| androidx.activity:activity-ktx | 1.12.0 | `viewModels {}` делегат |
| lifecycle-runtime-ktx | 2.10.0 | `repeatOnLifecycle`, `lifecycleScope` |
| lifecycle-viewmodel-ktx | 2.10.0 | ViewModel + `viewModelScope` |
| recyclerview | 1.4.0 | Список клиентов |
| material | 1.12.0 | FloatingActionButton, тема MaterialComponents |