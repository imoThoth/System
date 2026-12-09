package com.personalsystem.sync.web;

import com.personalsystem.sync.domain.InvalidRequest;
import com.personalsystem.sync.domain.Page;
import com.personalsystem.sync.domain.PushResult;
import com.personalsystem.sync.domain.SyncRecord;
import com.personalsystem.sync.domain.SyncService;
import com.personalsystem.sync.web.SyncDtos.PullResponse;
import com.personalsystem.sync.web.SyncDtos.PushRequest;
import com.personalsystem.sync.web.SyncDtos.PushResponse;
import com.personalsystem.sync.web.SyncDtos.RecordDto;
import com.personalsystem.sync.web.SyncDtos.StoredRecordDto;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

/** POST /v1/push and GET /v1/pull, as in sync-contract/openapi.yaml. */
@RestController
@RequestMapping("/v1")
class SyncController {
    private final SyncService sync;
    private final ObjectMapper json;

    SyncController(SyncService sync, ObjectMapper json) {
        this.sync = sync;
        this.json = json;
    }

    @PostMapping("/push")
    PushResponse push(@RequestBody PushRequest body) {
        List<RecordDto> records = body.records() == null ? null : body.records();
        List<SyncRecord> domain = records == null ? null : records.stream().map(this::toDomain).toList();
        PushResult result = sync.push(body.deviceId(), domain);
        return new PushResponse(result.stored(), result.ignored(), result.cursor());
    }

    @GetMapping("/pull")
    PullResponse pull(@RequestParam long since, @RequestParam(defaultValue = "500") int limit) {
        Page page = sync.pull(since, limit);
        List<StoredRecordDto> records = page.records().stream()
                .map(s -> new StoredRecordDto(
                        s.seq(),
                        s.record().type(),
                        s.record().id(),
                        s.record().schema(),
                        json.readTree(s.record().payloadJson()),
                        s.record().updatedAt(),
                        s.record().deviceId(),
                        s.record().deleted()))
                .toList();
        return new PullResponse(records, page.cursor(), page.more());
    }

    private SyncRecord toDomain(RecordDto r) {
        if (r.payload() == null || !r.payload().isObject()) {
            throw new InvalidRequest("Every record's payload must be a JSON object.");
        }
        return new SyncRecord(r.type(), r.id(), r.schema(), json.writeValueAsString(r.payload()), r.updatedAt(), r.deviceId(), r.deleted());
    }
}