package HaruIt.domain.records.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CaffeineLimitTest {

    @Test
    void 권고량은_체중_1kg당_2_5mg이고_소수점은_버린다() {
        assertThat(CaffeineLimit.dailyLimitMg(50)).isEqualTo(125);
        assertThat(CaffeineLimit.dailyLimitMg(41)).isEqualTo(102);   // 102.5 → 102
    }

    @Test
    void 체중이_없으면_권고량과_초과_여부는_null이다() {
        assertThat(CaffeineLimit.dailyLimitMg(null)).isNull();
        assertThat(CaffeineLimit.isOver(null, 500)).isNull();
    }

    @Test
    void 권고량과_같으면_초과가_아니고_넘으면_초과다() {
        assertThat(CaffeineLimit.isOver(125, 125)).isFalse();
        assertThat(CaffeineLimit.isOver(125, 126)).isTrue();
    }

    @Test
    void 권고량은_성인_권고량_400mg을_넘지_않는다() {
        assertThat(CaffeineLimit.dailyLimitMg(159)).isEqualTo(397);   // 397.5 → 397
        assertThat(CaffeineLimit.dailyLimitMg(160)).isEqualTo(400);
        assertThat(CaffeineLimit.dailyLimitMg(200)).isEqualTo(400);
    }
}
