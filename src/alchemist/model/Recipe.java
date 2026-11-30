
package alchemist.model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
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
    private static final Random RNG = new Random();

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
            case 4 -> {
                int extra = level - 3;
                r = new Recipe("Kamień Filozoficzny (Poz. " + level + ")",
                        "Poziom 4: Ostateczne Uzdrowienie",
                        "To już ostatni, najpotężniejszy wywar! Połącz cztery królewskie składniki, aby całkowicie przywrócić władcy dawne siły.");
                r.addIngredient(FallingEntity.Type.RED_CRYSTAL, 2 + extra);
                r.addIngredient(FallingEntity.Type.BLUE_CRYSTAL, 3 + extra);
                r.addIngredient(FallingEntity.Type.GOLDEN_FEATHER, 2 + (extra / 2));
                r.addIngredient(FallingEntity.Type.MUSHROOM, 4);
            }
            default -> {
                // Tryb Endless dopiero po ukończeniu 4. poziomu (od Poziomu 5 wzwyż)
                r = new Recipe("Eliksiry Arcymaga (Poz. " + level + ")",
                        "Poziom " + level + ": Tryb Nieskończony",
                        "Król w pełni wyzdrowiał! Teraz jako Nadworny Arcymag tworzysz coraz bardziej złożone, losowe wywary dla królestwa.");

                List<FallingEntity.Type> pool = new ArrayList<>(List.of(
                        FallingEntity.Type.MUSHROOM,
                        FallingEntity.Type.HERB,
                        FallingEntity.Type.MANDRAKE,
                        FallingEntity.Type.BLUE_CRYSTAL,
                        FallingEntity.Type.RED_CRYSTAL,
                        FallingEntity.Type.GOLDEN_FEATHER
                ));
                Collections.shuffle(pool, RNG);
                // W trybie Endless rośnie liczba różnych składników (od 3 aż do 5) oraz ich ilość
                int ingredientTypesCount = Math.min(5, 3 + (level - 5) / 2);
                int bonusAmount = (level - 5) / 3;
                for (int i = 0; i < ingredientTypesCount; i++) {
                    int amount = 2 + RNG.nextInt(2) + bonusAmount;
                    r.addIngredient(pool.get(i), amount);
                }
            }
        }
        return r;
    }
}
