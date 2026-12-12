package HaruIt.domain.home.controller;

import HaruIt.domain.home.dto.HomeMessageResponse;
import HaruIt.domain.home.service.HomeMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/home")
@RequiredArgsConstructor
public class HomeController {
    private final HomeMessageService homeMessageService;

    @GetMapping("/message")
    public HomeMessageResponse getMessage() {
        return homeMessageService.getToday();
    }
}
