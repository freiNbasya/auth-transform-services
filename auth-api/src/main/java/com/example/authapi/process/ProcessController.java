package com.example.authapi.process;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.authapi.process.dto.ProcessRequest;
import com.example.authapi.process.dto.ProcessResponse;
import com.example.authapi.security.AuthenticatedUser;

@RestController
@RequestMapping("/api")
public class ProcessController {

    private final ProcessService processService;

    public ProcessController(ProcessService processService) {
        this.processService = processService;
    }

    @PostMapping("/process")
    public ProcessResponse process(
            @AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody ProcessRequest request) {
        return new ProcessResponse(processService.process(user.id(), request.text()));
    }
}
