package HaruIt.domain.home.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class CheerMessagesTest {
    @Test
    void 같은_날에는_같은_기본_문구() {
        LocalDate date = LocalDate.of(2026, 12, 10);

        assertThat(CheerMessages.fallback(date))
                .isEqualTo(CheerMessages.fallback(date))
                .isIn(CheerMessages.FALLBACKS);
        assertThat(CheerMessages.fallback(date.plusDays(1))).isNotEqualTo(CheerMessages.fallback(date));
    }

    @Test
    void 프롬프트에는_날짜와_요일만_들어간다() {
        assertThat(CheerMessages.userMessage(LocalDate.of(2026, 12, 10)))
                .isEqualTo("오늘은 12월 10일 목요일이야. 오늘의 응원 한마디를 써 줘.");
    }

    @Test
    void 따옴표와_공백을_정리한다() {
        assertThat(CheerMessages.sanitize("  \"오늘도   힘내요.\"\n")).isEqualTo("오늘도 힘내요.");
        assertThat(CheerMessages.sanitize("“천천히 가도 괜찮아요.”")).isEqualTo("천천히 가도 괜찮아요.");
    }

    @Test
    void 금칙어나_빈_응답은_버린다() {
        assertThat(CheerMessages.sanitize("다이어트도 힘내요.")).isNull();
        assertThat(CheerMessages.sanitize("\"\"")).isNull();
        assertThat(CheerMessages.sanitize("  ")).isNull();
    }

    @Test
    void 날짜만_보고_학교_일정을_지어낸_문구는_버린다() {
        assertThat(CheerMessages.sanitize("겨울방학 토요일, 오늘은 푹 쉬어요.")).isNull();
        assertThat(CheerMessages.sanitize("개학이 얼마 안 남았어요, 힘내요.")).isNull();
        assertThat(CheerMessages.sanitize("기말고사 기간이라 지치죠? 잠은 꼭 챙겨요.")).isNull();
        assertThat(CheerMessages.sanitize("수능 끝나고 맞는 주말, 푹 쉬어요.")).isNull();
        assertThat(CheerMessages.sanitize("오늘도 일찍 자는 습관을 응원해요.")).isEqualTo("오늘도 일찍 자는 습관을 응원해요.");
    }

    @Test
    void 너무_길면_자른다() {
        assertThat(CheerMessages.sanitize("가".repeat(300))).hasSize(CheerMessages.MAX_LENGTH);
    }
}
