
package alchemist.model;

import java.util.LinkedHashMap;
import java.util.Map;
/**
 *
 * @author pawel
 */
public class Recipe {
    private final String potionName;
    private final String storyTitle;
    private final String storyText;
    private final Map<FallingEntity.Type, Integer> required = new LinkedHashMap<>();
    private final Map<FallingEntity.Type, Integer> collected = new LinkedHashMap<>();

    public Recipe(String potionName, String storyTitle, String storyText) {
        this.potionName = potionName;
        this.storyTitle = storyTitle;
        this.storyText = storyText;
    }

    public void addIngredient(FallingEntity.Type type, int count) {
        required.put(type, count);
        collected.put(type, 0);
    }

    public boolean needsIngredient(FallingEntity.Type type) {
        return required.containsKey(type) && collected.get(type) < required.get(type);
    }

    public boolean isPartOfRecipe(FallingEntity.Type type) {
        return required.containsKey(type);
    }

    public void collect(FallingEntity.Type type) {
        if (needsIngredient(type)) {
            collected.put(type, collected.get(type) + 1);
        }
    }

    public boolean isComplete() {
        for (FallingEntity.Type t : required.keySet()) {
            if (collected.get(t) < required.get(t)) return false;
        }
        return true;
    }

    public int getProgressPercent() {
        int totalReq = 0, totalCol = 0;
        for (FallingEntity.Type t : required.keySet()) {
            totalReq += required.get(t);
            totalCol += collected.get(t);
        }
        return totalReq == 0 ? 0 : (totalCol * 100) / totalReq;
    }

    public Map<FallingEntity.Type, Integer> getRequired() { return required; }
    public Map<FallingEntity.Type, Integer> getCollected() { return collected; }
    public String getPotionName() { return potionName; }
    public String getStoryTitle() { return storyTitle; }
    public String getStoryText() { return storyText; }

    // Generator kolejnych poziomów i fabuły o Królu
    public static Recipe createForLevel(int level) {
        Recipe r;
        switch (level) {
            case 1 -> {
                r = new Recipe("Wywar Zdrowia I",
                        "Poziom 1: Królewska Gorączka",
                        "Król zapadł na tajemniczą gorączkę! Uwarz podstawowy Wywar Zdrowia, łapiąc właściwe składniki i zestrzeliwując nietoperze.");
                r.addIngredient(FallingEntity.Type.MUSHROOM, 3);
                r.addIngredient(FallingEntity.Type.HERB, 2);
            }
            case 2 -> {
                r = new Recipe("Eliksir Wzmocniony II",
                        "Poziom 2: Mikstura była za słaba!",
                        "Posłaniec wrócił z zamku: Król wypił wywar, ale zadziałał za słabo! Musisz uwarzyć silniejszy eliksir z mandragorą i kryształem.");
                r.addIngredient(FallingEntity.Type.MANDRAKE, 3);
                r.addIngredient(FallingEntity.Type.BLUE_CRYSTAL, 2);
                r.addIngredient(FallingEntity.Type.HERB, 2);
            }
            case 3 -> {
                r = new Recipe("Esencja Królewska III",
                        "Poziom 3: Potrzebna pełna moc!",
                        "Gorączka ustępuje, lecz Król wciąż nie ma sił wstać z łoża. Czas sięgnąć po rzadkie Czerwone Kryształy i Złote Pióra!");
                r.addIngredient(FallingEntity.Type.RED_CRYSTAL, 3);
                r.addIngredient(FallingEntity.Type.GOLDEN_FEATHER, 2);
                r.addIngredient(FallingEntity.Type.MANDRAKE, 2);
            }
            default -> {
                int extra = level - 3;
                r = new Recipe("Kamień Filozoficzny (Poz. " + level + ")",
                        "Poziom " + level + ": Próba Arcymistrza",
                        "Król odzyskał zdrowie i mianował Cię Nadwornym Alchemikiem! Twórz kolejne mistrzowskie wywary pod coraz silniejszym naporem potworów.");
                r.addIngredient(FallingEntity.Type.RED_CRYSTAL, 2 + extra);
                r.addIngredient(FallingEntity.Type.BLUE_CRYSTAL, 2 + extra);
                r.addIngredient(FallingEntity.Type.GOLDEN_FEATHER, 2 + (extra / 2));
            }
        }
        return r;
    }
}
