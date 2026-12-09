package HaruIt.domain.records.controller;

import HaruIt.domain.records.entity.CaffeineIntake;
import HaruIt.domain.records.entity.CaffeineItem;
import HaruIt.domain.records.repository.CaffeineIntakeRepository;
import HaruIt.domain.records.repository.CaffeineItemRepository;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.support.IntegrationTest;
import HaruIt.support.LoginSessions;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class CaffeineDailyLimitApiTest {
    private static final String PASSWORD = "password1234";
    private static final LocalDate DAY = LocalDate.of(2026, 11, 20);

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private CaffeineItemRepository itemRepository;
    @Autowired private CaffeineIntakeRepository intakeRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void 체중을_입력하면_일별_상세에_권고량과_초과_여부가_나온다() throws Exception {
        User user = saveUser();
        Cookie session = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        setWeight(session, 40);                                   // 권고량 100mg
        CaffeineItem item = itemRepository.save(CaffeineItem.custom(user.getId(), "에너지음료", 80));
        intakeRepository.save(new CaffeineIntake(user.getId(), item, DAY.atTime(9, 0)));
        intakeRepository.save(new CaffeineIntake(user.getId(), item, DAY.atTime(13, 0)));   // 합계 160mg

        mvc.perform(get("/api/daily/{date}", DAY).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.caffeineMg").value(160))
                .andExpect(jsonPath("$.summary.caffeineLimitMg").value(100))
                .andExpect(jsonPath("$.summary.caffeineOverLimit").value(true));
    }

    @Test
    void 마시기_전_예측에서_오늘_합계와_권고량_초과_여부를_알려준다() throws Exception {
        User user = saveUser();
        Cookie session = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        setWeight(session, 40);                                   // 권고량 100mg
        CaffeineItem item = itemRepository.save(CaffeineItem.custom(user.getId(), "에너지음료", 80));
        intakeRepository.save(new CaffeineIntake(user.getId(), item, DAY.atTime(9, 0)));
        intakeRepository.save(new CaffeineIntake(user.getId(), item, DAY.minusDays(1).atTime(9, 0)));   // 전날은 제외

        mvc.perform(get("/api/records/caffeine/forecast").cookie(session)
                        .param("itemId", String.valueOf(item.getId()))
                        .param("at", DAY.atTime(15, 0).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyLimitMg").value(100))
                .andExpect(jsonPath("$.todayTotalIfDrinkMg").value(160))
                .andExpect(jsonPath("$.overDailyLimitIfDrink").value(true));
    }

    @Test
    void 체중을_입력하지_않으면_권고량과_초과_여부는_null이다() throws Exception {
        User user = saveUser();
        Cookie session = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        CaffeineItem item = itemRepository.save(CaffeineItem.custom(user.getId(), "에너지음료", 80));

        mvc.perform(get("/api/daily/{date}", DAY).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.caffeineLimitMg").value(nullValue()))
                .andExpect(jsonPath("$.summary.caffeineOverLimit").value(nullValue()));

        mvc.perform(get("/api/records/caffeine/forecast").cookie(session)
                        .param("itemId", String.valueOf(item.getId()))
                        .param("at", DAY.atTime(15, 0).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todayTotalIfDrinkMg").value(80))
                .andExpect(jsonPath("$.dailyLimitMg").value(nullValue()))
                .andExpect(jsonPath("$.overDailyLimitIfDrink").value(nullValue()));
    }

    @Test
    void 체중은_20_200kg만_입력할_수_있고_닉네임만_바꾸면_체중은_유지된다() throws Exception {
        User user = saveUser();
        Cookie session = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        setWeight(session, 55);

        mvc.perform(patch("/api/users/me").cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"weightKg\":10}"))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/api/users/me").cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"새닉네임\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(55));
    }

    @Test
    void 체중을_지우면_권고량_계산이_중단된다() throws Exception {
        User user = saveUser();
        Cookie session = LoginSessions.login(mvc, user.getEmail(), PASSWORD);
        setWeight(session, 40);

        mvc.perform(delete("/api/users/me/weight").cookie(session))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/users/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(nullValue()));
        mvc.perform(get("/api/daily/{date}", DAY).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.caffeineLimitMg").value(nullValue()))
                .andExpect(jsonPath("$.summary.caffeineOverLimit").value(nullValue()));
    }

    private void setWeight(Cookie session, int weightKg) throws Exception {
        mvc.perform(patch("/api/users/me").cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"weightKg\":" + weightKg + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(weightKg));
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", passwordEncoder.encode(PASSWORD), "유저" + unique));
    }
}
