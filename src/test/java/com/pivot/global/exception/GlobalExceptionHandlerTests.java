package com.pivot.global.exception;

import com.pivot.global.response.CustomResponse;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTests {
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    @DisplayName("입력 오류를 공통 400 응답으로 반환한다")
    void invalidInput() throws Exception {
        for (String body : new String[]{"{}", "{"}) {
            mvc.perform(post("/test").contentType("application/json").content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.length()").value(4))
                    .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()));
        }
        mvc.perform(get("/parameter")).andExpect(status().isBadRequest());
        mvc.perform(get("/parameter").param("id", "bad")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("업무 오류와 서버 오류는 지정된 응답을 반환한다")
    void exceptions() throws Exception {
        mvc.perform(get("/business")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
        mvc.perform(get("/unexpected")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("서버 오류가 발생했습니다."));
    }

    @Test
    @DisplayName("표준 HTTP 오류와 필요한 헤더를 유지한다")
    void standardErrors() throws Exception {
        mvc.perform(get("/missing")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mvc.perform(put("/test")).andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow")).andExpect(jsonPath("$.status").value(405));
        mvc.perform(post("/test").contentType("text/plain").content("text"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.status").value(415));
    }

    @Test
    @DisplayName("성공 데이터와 본문 없는 응답을 그대로 유지한다")
    void success() throws Exception {
        mvc.perform(post("/test").contentType("application/json").content("{\"name\":\"fixture\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.name").value("fixture"))
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("요청이 성공했습니다."))
                .andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/test")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.name").value("fixture"))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("요청이 성공했습니다."))
                .andExpect(jsonPath("$.length()").value(4));
        mvc.perform(delete("/test")).andExpect(status().isNoContent()).andExpect(content().string(""));
    }

    record Input(@NotBlank String name) {}

    @RestController
    static class TestController {
        @PostMapping(value = "/test", consumes = "application/json")
        @ResponseStatus(HttpStatus.CREATED)
        CustomResponse<Input> create(@Valid @RequestBody Input input) { return CustomResponse.created(input); }
        @GetMapping("/test")
        CustomResponse<Input> get() { return CustomResponse.success(new Input("fixture")); }
        @DeleteMapping("/test")
        ResponseEntity<Void> remove() { return ResponseEntity.noContent().build(); }
        @GetMapping("/parameter")
        CustomResponse<Long> parameter(@RequestParam("id") long id) { return CustomResponse.success(id); }
        @GetMapping("/business")
        void business() { throw new BusinessException(CommonErrorCode.CONFLICT); }
        @GetMapping("/unexpected")
        void unexpected() { throw new IllegalStateException("internal-detail-fixture"); }
    }
}
