package ru.itmo.airlines.core.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.airlines.core.api.RunLifecycleApi;
import ru.itmo.airlines.core.api.model.FailRunRequest;
import ru.itmo.airlines.core.api.model.RunAnalytics;
import ru.itmo.airlines.core.api.model.StartRunResponse;
import ru.itmo.airlines.core.service.RunLifecycleService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class RunLifecycleController implements RunLifecycleApi {

    private final RunLifecycleService runLifecycleService;

    @Override
    public StartRunResponse startRun(UUID runId) {
        var result = runLifecycleService.start(runId);
        return new StartRunResponse(result.flightId(), result.airlineAccountId());
    }

    @Override
    public void pauseRun(UUID runId, String idempotencyKey) {
        runLifecycleService.pause(runId, idempotencyKey);
    }

    @Override
    public void resumeRun(UUID runId, String idempotencyKey) {
        runLifecycleService.resume(runId, idempotencyKey);
    }

    @Override
    public void cancelRun(UUID runId, String idempotencyKey) {
        runLifecycleService.cancel(runId, idempotencyKey);
    }

    @Override
    public void failRun(UUID runId, String idempotencyKey, FailRunRequest request) {
        runLifecycleService.fail(runId, idempotencyKey, request.getReason());
    }

    @Override
    public void finishRun(UUID runId, RunAnalytics analytics) {
        runLifecycleService.finish(runId, analytics);
    }
}
