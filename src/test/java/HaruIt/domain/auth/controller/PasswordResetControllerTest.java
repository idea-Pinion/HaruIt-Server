package HaruIt.domain.auth.controller;

import HaruIt.domain.auth.controller.PasswordResetController;
import HaruIt.domain.auth.service.PasswordResetService;
import HaruIt.domain.auth.dto.PasswordResetRequestDto;
import HaruIt.global.security.SessionTerminator;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PasswordResetControllerTest {

    @Test
    void 비밀번호를_재설정하면_해당_사용자의_모든_세션을_끊는다() {
        PasswordResetService service = mock(PasswordResetService.class);
        SessionTerminator terminator = mock(SessionTerminator.class);
        PasswordResetRequestDto dto = new PasswordResetRequestDto();
        when(service.resetPassword(dto)).thenReturn(7L);

        new PasswordResetController(service, terminator).resetPassword(dto);

        InOrder order = inOrder(service, terminator);
        order.verify(service).resetPassword(dto);
        order.verify(terminator).terminateAll(7L);
    }
}
