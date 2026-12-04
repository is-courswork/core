import "@typespec/http";
import "@typespec/openapi";
import "../common/errors.tsp";
import "../common/types.tsp";
import "./report.tsp";

using Http;
using OpenAPI;

namespace Airlines.Core;

model StartRunResponse {
  flightId: uuid;
  airlineAccountId: uuid;
}

model FailRunRequest {
  @minLength(1)
  reason: string;
}

@route("/run/{runId}")
@tag("RunLifecycle")
interface RunLifecycle {
  /** Под блокировкой Run валидирует DRAFT и настройки, создаёт рейс, кресла и счёт, фиксирует RUNNING. Повтор подтверждённого запуска возвращает исходные идентификаторы. */
  @post
  @route("/start")
  @operationId("startRun")
  start(@path runId: uuid):
    | StartRunResponse
    | BadRequestError
    | NotFoundError
    | ConflictError;

  /** Фиксирует RUNNING → PAUSED. Повтор команды возвращает её прежний результат, в том числе после последующего resume. */
  @post
  @route("/pause")
  @operationId("pauseRun")
  pause(
    @path runId: uuid,
    @header("Idempotency-Key") idempotencyKey: CommandKey,
  ):
    | {
        @statusCode _: 204;
      }
    | BadRequestError
    | NotFoundError
    | ConflictError;

  /** Фиксирует PAUSED → RUNNING для существующего исполнителя. */
  @post
  @route("/resume")
  @operationId("resumeRun")
  resume(
    @path runId: uuid,
    @header("Idempotency-Key") idempotencyKey: CommandKey,
  ):
    | {
        @statusCode _: 204;
      }
    | BadRequestError
    | NotFoundError
    | ConflictError;

  /** Завершает RUNNING или PAUSED статусом CANCELLED без отчёта. */
  @post
  @route("/cancel")
  @operationId("cancelRun")
  cancel(
    @path runId: uuid,
    @header("Idempotency-Key") idempotencyKey: CommandKey,
  ):
    | {
        @statusCode _: 204;
      }
    | BadRequestError
    | NotFoundError
    | ConflictError;

  /** Фиксирует FAILED и причину сбоя активного прогона, включая потерю исполнителя. */
  @post
  @route("/fail")
  @operationId("failRun")
  fail(
    @path runId: uuid,
    @header("Idempotency-Key") idempotencyKey: CommandKey,
    @body request: FailRunRequest,
  ):
    | {
        @statusCode _: 204;
      }
    | BadRequestError
    | NotFoundError
    | ConflictError;

  /** Закрывает регистрацию, сохраняет итоговый отчёт и переводит RUNNING в FINISHED одной транзакцией. Повтор для FINISHED подтверждает то же завершение. */
  @post
  @route("/finish")
  @operationId("finishRun")
  finish(@path runId: uuid, @body analytics?: RunAnalytics):
    | {
        @statusCode _: 204;
      }
    | BadRequestError
    | NotFoundError
    | ConflictError;
}
