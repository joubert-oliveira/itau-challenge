package com.example.people.interfaces.rest.position;

import com.example.people.application.position.CreatePositionUseCase;
import com.example.people.application.position.GetPositionUseCase;
import com.example.people.application.position.PositionResult;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Endpoints de cargos. Só traduz HTTP; nenhuma regra aqui. */
@RestController
@RequestMapping("/api/v1/positions")
public class PositionController {

    private final CreatePositionUseCase createPosition;
    private final GetPositionUseCase getPosition;

    public PositionController(CreatePositionUseCase createPosition, GetPositionUseCase getPosition) {
        this.createPosition = createPosition;
        this.getPosition = getPosition;
    }

    @PostMapping
    public ResponseEntity<PositionResponse> create(@RequestBody CreatePositionRequest request) {
        PositionResult created = createPosition.execute(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(PositionResponse.from(created));
    }

    @GetMapping("/{id}")
    public PositionResponse get(@PathVariable UUID id) {
        return PositionResponse.from(getPosition.execute(id));
    }
}
