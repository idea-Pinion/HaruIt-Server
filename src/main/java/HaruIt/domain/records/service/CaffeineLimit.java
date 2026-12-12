package HaruIt.domain.records.service;

public final class CaffeineLimit {
    public static final double TEEN_MG_PER_KG = 2.5;
    public static final int ADULT_MAX_MG = 400;

    private CaffeineLimit() {}

    public static Integer dailyLimitMg(Integer weightKg) {
        if (weightKg == null) return null;
        return Math.min((int) Math.floor(weightKg * TEEN_MG_PER_KG), ADULT_MAX_MG);
    }

    public static Boolean isOver(Integer limitMg, int totalMg) {
        if (limitMg == null) return null;
        return totalMg > limitMg;
    }
}
