package ru.itmo.airlines.core.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.RestController;

import ru.itmo.airlines.core.api.RunLifecycleApi;
import ru.itmo.airlines.core.api.model.FailRunRequest;
import ru.itmo.airlines.core.api.model.StartRunResponse;
import ru.itmo.airlines.core.exception.OperationNotImplementedException;

@RestController
public class RunLifecycleController implements RunLifecycleApi {

    @Override
    public StartRunResponse startRun(UUID runId) {
        // TODO: В одной транзакции взять Run через findByIdForUpdate, как при сохранении настроек (404 при отсутствии).
        // Для повтора начатого запуска вернуть прежние flightId и airlineAccountId; терминальный статус — 409.
        // Для DRAFT загрузить полный RunSettings и повторить его бизнес-валидацию, включая границы времени (400).
        // Создать по настройкам один Flight, места обоих классов и счёт AIRLINE с нулевым балансом.
        // Использовать существующую логику FlightService в той же транзакции; гарантировать уникальность рейса на Run.
        // Установить startedAt и RUNNING. При ошибке откатить весь старт. После commit вернуть оба ID (200).
        // Виртуальные часы, очередь и генератор случайных чисел инициализирует вызывающий симулятор.
        throw new OperationNotImplementedException("startRun");
    }

    @Override
    public void pauseRun(UUID runId, String idempotencyKey) {
        // TODO: Зафиксировать RUNNING → PAUSED под блокировкой Run. Границу между событиями выбирает симулятор.
        // Сохранить ключ, вид команды и успешный результат в той же транзакции. При повторе вернуть 204
        // до проверки текущего статуса: запоздалый повтор после resume не должен снова остановить прогон.
        // Неизвестный Run — 404, новый недопустимый переход или переиспользование ключа для другой команды — 409.
        throw new OperationNotImplementedException("pauseRun");
    }

    @Override
    public void resumeRun(UUID runId, String idempotencyKey) {
        // TODO: Под блокировкой Run сначала проверить сохранённый результат команды, затем разрешить PAUSED → RUNNING.
        // Сохранить переход и ключ атомарно. Повтор возвращает 204, в том числе после последующей паузы.
        // Не менять startedAt, настройки, рейс или билеты. Неизвестный Run — 404, конфликт ключа или статуса — 409.
        throw new OperationNotImplementedException("resumeRun");
    }

    @Override
    public void cancelRun(UUID runId, String idempotencyKey) {
        // TODO: Под блокировкой Run перевести RUNNING или PAUSED в CANCELLED, установить finishedAt по часам Core.
        // Оставить билеты и балансы в подтверждённом состоянии; отчёт при отмене не создавать.
        // Атомарно запомнить результат команды и вернуть 204 на повтор. 404 для неизвестного Run,
        // 409 для несовместимого перехода/ключа. Подтверждённый FINISHED нельзя перезаписать отменой.
        throw new OperationNotImplementedException("cancelRun");
    }

    @Override
    public void failRun(UUID runId, String idempotencyKey, FailRunRequest request) {
        // TODO: По подтверждению симулятора об ошибке или утрате очереди перевести RUNNING/PAUSED в FAILED.
        // Под блокировкой записать finishedAt, причину request.reason для диагностики и результат команды.
        // Данные совершённых операций сохранить; отчёт не создавать. Ответ и повтор с тем же ключом и причиной — 204.
        // 404 для неизвестного Run; 409 при иной причине под тем же ключом или недопустимом переходе,
        // в том числе если finish уже подтвердился. Обнаружение утраты исполнителя выполняется вне этого метода.
        throw new OperationNotImplementedException("failRun");
    }

    @Override
    public void finishRun(UUID runId) {
        // TODO: Обработать сигнал симулятора о вылете. Заблокировать Run; FINISHED подтверждать повторно (204).
        // Для RUNNING в одной транзакции сохранить единственный отчёт по runId, выставить FINISHED и finishedAt.
        // При ошибке не фиксировать частичный результат. Неизвестный Run — 404, иной статус — 409.
        // Состав отчёта согласуется отдельно. Время вылета, графики и метрики симулятора в запросе отсутствуют.
        throw new OperationNotImplementedException("finishRun");
    }
}
