package com.example.data.repository

import com.example.data.model.FoodItem
import com.example.data.model.IndianFoodCatalog
import com.example.util.FoodImageHelper

object FoodRepository {

    val categories = listOf(
        "All",
        "Breakfast Options",
        "Healthy Snacks",
        "Lean Proteins",
        "Whole Grains",
        "Superfoods & Bowls",
        "Vegetables & Salads",
        "Beverages & Hydration",
        "Healthy Fats"
    )

    val regions = listOf(
        "All Regions",
        "North India",
        "South India",
        "East India",
        "West India",
        "Central India",
        "Northeast India",
        "Global"
    )

    val dietaryTypes = listOf(
        "All Diets",
        "Vegetarian",
        "Vegan",
        "Eggetarian",
        "Non-Vegetarian"
    )

    val nutritionFilters = listOf(
        "All Nutrition",
        "High Protein (14g+)",
        "High Fiber (6g+)",
        "Low Calorie (<260)",
        "Millet / Low GI"
    )

    val allFoods: List<FoodItem> by lazy {
        val indianItems = IndianFoodCatalog.indianBreakfasts + IndianFoodCatalog.expandedIndianDishes
        val baseItems = baseGlobalFoods
        (indianItems + baseItems)
            .distinctBy { it.name.lowercase() }
            .map { food ->
                food.copy(
                    imageUrl = FoodImageHelper.resolveFoodImageUrl(food.name, null)
                )
            }
    }

    private val baseGlobalFoods: List<FoodItem> by lazy {
        listOf(
            // ==========================================
            // 1. BREAKFAST OPTIONS (40+ items)
            // ==========================================
            FoodItem("🥑", "Avocado Sourdough with Poached Egg", "Breakfast Options", 380, 16, 32, 19, 8, "1 plate", FoodImageHelper.AVOCADO_TOAST_URL),
            FoodItem("🥣", "Steel-Cut Oats with Blueberries & Walnuts", "Breakfast Options", 340, 10, 48, 12, 7, "1 bowl (250g)", FoodImageHelper.OATMEAL_BERRY_URL),
            FoodItem("🥛", "Greek Yogurt Parfait with Mixed Berries & Chia", "Breakfast Options", 260, 22, 28, 5, 6, "1 cup (220g)", FoodImageHelper.GREEK_YOGURT_URL),
            FoodItem("🍳", "Spinach & Mushroom 3-Egg White Scramble", "Breakfast Options", 190, 24, 6, 6, 3, "1 plate", FoodImageHelper.EGGS_SCRAMBLE_URL),
            FoodItem("🌱", "Overnight Chia Pudding with Almond Milk", "Breakfast Options", 240, 8, 22, 12, 10, "1 jar (200g)", FoodImageHelper.CHIA_PUDDING_URL),
            FoodItem("🥞", "High-Protein Banana Oat Pancakes", "Breakfast Options", 320, 20, 44, 6, 7, "3 small pancakes", FoodImageHelper.OATMEAL_BERRY_URL),
            FoodItem("🫘", "Sprouted Moong & Veggie Breakfast Cheela", "Breakfast Options", 210, 14, 28, 4, 6, "2 savory crepes", FoodImageHelper.SUPERFOOD_BOWL_URL),
            FoodItem("🍞", "Almond Butter & Sliced Banana on Sprouted Toast", "Breakfast Options", 290, 9, 36, 13, 6, "1 slice toast", FoodImageHelper.AVOCADO_TOAST_URL),
            FoodItem("🥗", "Warm Breakfast Quinoa Bowl with Cinnamon", "Breakfast Options", 310, 11, 49, 7, 6, "1 bowl (200g)", FoodImageHelper.QUINOA_GRAIN_URL),
            FoodItem("🍳", "Mediterranean Shakshuka with Feta & Basil", "Breakfast Options", 280, 15, 18, 16, 5, "1 skillet serving", FoodImageHelper.EGGS_SCRAMBLE_URL),
            FoodItem("🥣", "Golden Turmeric Overnight Oats with Flaxseed", "Breakfast Options", 295, 11, 42, 9, 8, "1 jar (200g)", FoodImageHelper.OATMEAL_BERRY_URL),
            FoodItem("🧈", "Scrambled Organic Tofu with Bell Peppers", "Breakfast Options", 220, 18, 10, 11, 5, "1 plate (200g)", FoodImageHelper.TOFU_STIRFRY_URL),
            FoodItem("🍞", "Smoked Wild Salmon on Seeded Rye Bread", "Breakfast Options", 310, 23, 26, 10, 5, "1 open sandwich", FoodImageHelper.SALMON_BOWL_URL),
            FoodItem("🥣", "Apple Cinnamon Warm Buckwheat Porridge", "Breakfast Options", 270, 9, 46, 5, 7, "1 bowl (220g)", FoodImageHelper.OATMEAL_BERRY_URL),
            FoodItem("🥛", "Cottage Cheese Bowl with Raspberries & Flax", "Breakfast Options", 210, 25, 16, 4, 5, "1 cup (200g)", FoodImageHelper.GREEK_YOGURT_URL),
            FoodItem("🥬", "Green Power Smoothie Bowl with Granola", "Breakfast Options", 290, 14, 42, 8, 9, "1 bowl (300ml)", FoodImageHelper.GREEN_SMOOTHIE_URL),
            FoodItem("🍳", "Veggie Frittata with Broccoli & Sweet Potato", "Breakfast Options", 250, 17, 18, 12, 4, "2 slices", FoodImageHelper.EGGS_SCRAMBLE_URL),
            FoodItem("🫘", "Savory Lentil & Spinach Breakfast Bowl", "Breakfast Options", 260, 16, 38, 3, 9, "1 bowl (220g)", FoodImageHelper.TURMERIC_LENTIL_URL),
            FoodItem("🍞", "Ricotta & Crushed Blackberry Sourdough", "Breakfast Options", 260, 12, 34, 7, 5, "1 slice", FoodImageHelper.AVOCADO_TOAST_URL),
            FoodItem("🥣", "Matcha Coconut Chia Seed Pudding", "Breakfast Options", 225, 7, 18, 13, 9, "1 jar (180g)", FoodImageHelper.CHIA_PUDDING_URL),

            // ==========================================
            // 2. HEALTHY SNACKS (30+ items)
            // ==========================================
            FoodItem("🥜", "Raw California Almonds & Walnuts Mix", "Healthy Snacks", 175, 6, 6, 15, 3, "1 handful (30g)", FoodImageHelper.NUTS_SEEDS_URL),
            FoodItem("🫛", "Steamed Sea Salt Edamame Pods", "Healthy Snacks", 120, 12, 9, 5, 5, "1 cup (155g)", FoodImageHelper.TOFU_STIRFRY_URL),
            FoodItem("🥕", "Crunchy Baby Carrots with Garlic Hummus", "Healthy Snacks", 140, 5, 18, 6, 5, "1 serving (120g)", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🍎", "Crisp Honeycrisp Apple Slices with Peanut Butter", "Healthy Snacks", 190, 4, 26, 9, 4, "1 apple + 1 tbsp", FoodImageHelper.FRESH_FRUIT_URL),
            FoodItem("🫘", "Roasted Spiced Chickpeas (Crispy)", "Healthy Snacks", 160, 7, 24, 4, 6, "1/2 cup (75g)", FoodImageHelper.TURMERIC_LENTIL_URL),
            FoodItem("🥒", "Cucumber Slices with Herbed Greek Yogurt Dip", "Healthy Snacks", 85, 8, 7, 2, 2, "1 bowl (150g)", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🎃", "Toasted Salt-Free Pumpkin Seeds (Pepitas)", "Healthy Snacks", 155, 7, 5, 13, 2, "1 oz (28g)", FoodImageHelper.NUTS_SEEDS_URL),
            FoodItem("🍫", "85% Dark Chocolate Square with Pistachios", "Healthy Snacks", 160, 4, 12, 11, 3, "2 squares + nuts", FoodImageHelper.NUTS_SEEDS_URL),
            FoodItem("🍓", "Fresh Strawberries & Blueberries Cup", "Healthy Snacks", 65, 1, 15, 0, 4, "1 large cup (150g)", FoodImageHelper.FRESH_FRUIT_URL),
            FoodItem("🧀", "Organic String Cheese with Seed Crackers", "Healthy Snacks", 150, 10, 12, 7, 3, "1 piece + crackers", FoodImageHelper.SUPERFOOD_BOWL_URL),
            FoodItem("🫒", "Kalamata & Green Olives Mix with Rosemary", "Healthy Snacks", 110, 1, 3, 11, 2, "10 olives (45g)", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🥑", "Guacamole with Baked Flaxseed Tortilla Chips", "Healthy Snacks", 195, 4, 18, 13, 6, "1/4 cup + chips", FoodImageHelper.AVOCADO_TOAST_URL),
            FoodItem("🥥", "Toasted Coconut Flakes & Cacao Nibs", "Healthy Snacks", 140, 2, 7, 12, 4, "1 oz (28g)", FoodImageHelper.NUTS_SEEDS_URL),
            FoodItem("🥚", "Hard-Boiled Pasture-Raised Egg with Paprika", "Healthy Snacks", 75, 6, 0, 5, 0, "1 large egg", FoodImageHelper.EGGS_SCRAMBLE_URL),
            FoodItem("🥦", "Raw Cauliflower & Broccoli with Tahini Dip", "Healthy Snacks", 125, 5, 11, 7, 5, "1 cup + 1 tbsp dip", FoodImageHelper.ROASTED_VEGGIES_URL),

            // ==========================================
            // 3. LEAN PROTEINS (30+ items)
            // ==========================================
            FoodItem("🐟", "Grilled Wild Alaskan Sockeye Salmon", "Lean Proteins", 280, 34, 0, 14, 0, "1 fillet (170g)", FoodImageHelper.SALMON_BOWL_URL),
            FoodItem("🍗", "Herb-Crusted Grilled Skinless Chicken Breast", "Lean Proteins", 220, 42, 0, 5, 0, "1 breast (180g)", FoodImageHelper.GRILLED_CHICKEN_URL),
            FoodItem("🐟", "Pan-Seared Pacific Wild Halibut", "Lean Proteins", 185, 36, 0, 4, 0, "1 fillet (160g)", FoodImageHelper.SALMON_BOWL_URL),
            FoodItem("🧈", "Firm Organic Sprouted Tofu Steak", "Lean Proteins", 180, 20, 4, 10, 3, "200g block", FoodImageHelper.TOFU_STIRFRY_URL),
            FoodItem("🟫", "Indonesian Fermented Tempeh Cubes", "Lean Proteins", 220, 22, 10, 12, 7, "120g sautéed", FoodImageHelper.TOFU_STIRFRY_URL),
            FoodItem("🫘", "Simmered Brown Lentils (High Iron)", "Lean Proteins", 230, 18, 40, 1, 16, "1 cup cooked (200g)", FoodImageHelper.TURMERIC_LENTIL_URL),
            FoodItem("🐟", "Wild Atlantic Cod Fillet with Lemon & Thyme", "Lean Proteins", 145, 30, 0, 2, 0, "1 fillet (170g)", FoodImageHelper.SALMON_BOWL_URL),
            FoodItem("🦃", "Lean Turkey Breast Cutlet (Herb Seared)", "Lean Proteins", 195, 38, 0, 4, 0, "1 cutlet (160g)", FoodImageHelper.GRILLED_CHICKEN_URL),
            FoodItem("🫘", "Sprouted French Green Lentils", "Lean Proteins", 215, 17, 36, 1, 14, "1 cup cooked", FoodImageHelper.TURMERIC_LENTIL_URL),
            FoodItem("🫘", "Organic Black Beans with Cumin & Lime", "Lean Proteins", 225, 15, 41, 1, 15, "1 cup simmered", FoodImageHelper.SUPERFOOD_BOWL_URL),
            FoodItem("🥛", "Organic Whey / Plant Protein Shake (Clean)", "Lean Proteins", 150, 28, 4, 2, 2, "1 scoop in water", FoodImageHelper.GREEN_SMOOTHIE_URL),
            FoodItem("🧀", "Low-Sodium Cottage Cheese (Cultured)", "Lean Proteins", 160, 26, 6, 2, 0, "1 cup (220g)", FoodImageHelper.GREEK_YOGURT_URL),
            FoodItem("🫘", "Steamed Cannellini White Kidney Beans", "Lean Proteins", 210, 16, 38, 1, 13, "1 cup cooked", FoodImageHelper.SUPERFOOD_BOWL_URL),
            FoodItem("🐟", "Sardines in Olive Oil with Lemon Zest", "Lean Proteins", 210, 24, 0, 12, 0, "1 can drained (100g)", FoodImageHelper.SALMON_BOWL_URL),
            FoodItem("🥚", "Pasture-Raised Organic Whole Eggs (2 eggs)", "Lean Proteins", 145, 13, 1, 10, 0, "2 whole eggs", FoodImageHelper.EGGS_SCRAMBLE_URL),

            // ==========================================
            // 4. WHOLE GRAINS & ANCIENT GRAINS (25+ items)
            // ==========================================
            FoodItem("🌾", "Steamed Organic Tri-Color Quinoa", "Whole Grains", 220, 8, 39, 4, 5, "1 cup cooked (185g)", FoodImageHelper.QUINOA_GRAIN_URL),
            FoodItem("🌾", "Long-Grain Brown Basmati Rice", "Whole Grains", 215, 5, 45, 2, 4, "1 cup cooked (195g)", FoodImageHelper.QUINOA_GRAIN_URL),
            FoodItem("🌾", "Wild Rice Pilaf with Parsley & Garlic", "Whole Grains", 165, 7, 35, 1, 3, "1 cup cooked (160g)", FoodImageHelper.QUINOA_GRAIN_URL),
            FoodItem("🌾", "Cracked Wheat Bulgur (Middle Eastern)", "Whole Grains", 150, 6, 34, 0, 8, "1 cup cooked (180g)", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🌾", "Ancient Grain Farro with Rosemary", "Whole Grains", 200, 7, 41, 1, 6, "1 cup cooked (190g)", FoodImageHelper.QUINOA_GRAIN_URL),
            FoodItem("🌾", "Roasted Buckwheat Kasha Groats", "Whole Grains", 185, 6, 39, 1, 5, "1 cup cooked (170g)", FoodImageHelper.OATMEAL_BERRY_URL),
            FoodItem("🌾", "Pearled Barley with Sautéed Shallots", "Whole Grains", 190, 4, 44, 1, 6, "1 cup cooked", FoodImageHelper.QUINOA_GRAIN_URL),
            FoodItem("🌾", "Golden Hulled Millet Pilaf", "Whole Grains", 205, 6, 41, 2, 4, "1 cup cooked", FoodImageHelper.QUINOA_GRAIN_URL),
            FoodItem("🍞", "100% Sprouted Ezekiel Bread Slice", "Whole Grains", 80, 5, 15, 1, 3, "1 slice (34g)", FoodImageHelper.AVOCADO_TOAST_URL),
            FoodItem("🍞", "Artisanal Whole Wheat Sourdough", "Whole Grains", 140, 6, 26, 1, 3, "1 medium slice (50g)", FoodImageHelper.AVOCADO_TOAST_URL),
            FoodItem("🌾", "Whole Grain Sorghum (Gluten-Free)", "Whole Grains", 210, 6, 46, 2, 6, "1 cup cooked", FoodImageHelper.QUINOA_GRAIN_URL),
            FoodItem("🌾", "Teff Grain Porridge (Ethiopian Supergrain)", "Whole Grains", 255, 10, 50, 2, 7, "1 cup cooked", FoodImageHelper.OATMEAL_BERRY_URL),

            // ==========================================
            // 5. SUPERFOODS & NOURISH BOWLS (30+ items)
            // ==========================================
            FoodItem("🥗", "Salmon, Quinoa & Kale Mediterranean Bowl", "Superfoods & Bowls", 540, 38, 42, 22, 10, "1 bowl (420g)", FoodImageHelper.SALMON_BOWL_URL),
            FoodItem("🥗", "Rainbow Veggie & Tahini Glow Bowl", "Superfoods & Bowls", 390, 16, 48, 15, 12, "1 bowl (380g)", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🍲", "Golden Turmeric Lentil Dahl with Spinach", "Superfoods & Bowls", 410, 22, 54, 11, 14, "1 bowl (350g)", FoodImageHelper.TURMERIC_LENTIL_URL),
            FoodItem("🥗", "Sesame Crusted Tofu & Edamame Poke Bowl", "Superfoods & Bowls", 430, 28, 38, 18, 9, "1 bowl (400g)", FoodImageHelper.TOFU_STIRFRY_URL),
            FoodItem("🥗", "Roasted Sweet Potato, Chickpea & Arugula Bowl", "Superfoods & Bowls", 420, 14, 62, 14, 13, "1 bowl (390g)", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🥗", "Moroccan Spiced Lentil & Beet Superbowl", "Superfoods & Bowls", 380, 17, 56, 9, 15, "1 bowl (370g)", FoodImageHelper.SUPERFOOD_BOWL_URL),
            FoodItem("🥗", "Lemon Herb Grilled Chicken Grain Bowl", "Superfoods & Bowls", 490, 44, 38, 16, 8, "1 bowl (410g)", FoodImageHelper.GRILLED_CHICKEN_URL),
            FoodItem("🍲", "Sprouted Bean & Vegetable Minestrone", "Superfoods & Bowls", 280, 14, 46, 4, 11, "1 large bowl (400g)", FoodImageHelper.TURMERIC_LENTIL_URL),
            FoodItem("🥗", "Avocado, Mango & Black Bean Fiesta Bowl", "Superfoods & Bowls", 410, 13, 58, 16, 12, "1 bowl (380g)", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🍲", "Miso Shiitake Mushroom Broth with Bok Choy", "Superfoods & Bowls", 180, 10, 22, 5, 6, "1 bowl (350ml)", FoodImageHelper.TOFU_STIRFRY_URL),

            // ==========================================
            // 6. VEGETABLES & SALADS (30+ items)
            // ==========================================
            FoodItem("🥦", "Steamed Garlic Broccoli with Olive Oil", "Vegetables & Salads", 85, 4, 10, 4, 5, "1 cup (150g)", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🥬", "Massaged Kale & Lemon Tahini Salad", "Vegetables & Salads", 130, 5, 12, 8, 4, "1 large bowl", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🥬", "Baby Spinach with Sliced Almonds & Garlic", "Vegetables & Salads", 90, 4, 5, 6, 3, "1 plate sautéed", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🫑", "Roasted Red & Yellow Bell Peppers", "Vegetables & Salads", 65, 2, 11, 2, 3, "1 cup roasted", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🥒", "Persian Cucumber & Cherry Tomato Salad", "Vegetables & Salads", 70, 2, 10, 3, 3, "1 medium bowl", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🌱", "Charred Asparagus Spears with Lemon", "Vegetables & Salads", 60, 4, 6, 3, 4, "8 spears (140g)", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🍠", "Roasted Sweet Potato Wedges (Skin-On)", "Vegetables & Salads", 140, 2, 30, 2, 5, "1 cup wedges (140g)", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🥦", "Spiced Turmeric Roasted Cauliflower", "Vegetables & Salads", 80, 3, 11, 3, 4, "1 cup florets", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🍆", "Grilled Mediterranean Eggplant Rounds", "Vegetables & Salads", 95, 2, 12, 5, 4, "1 plate (150g)", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🥬", "Steamed Baby Bok Choy with Ginger", "Vegetables & Salads", 45, 3, 5, 2, 3, "2 heads steamed", FoodImageHelper.TOFU_STIRFRY_URL),
            FoodItem("🍄", "Pan-Sautéed Wild Shiitake & Cremini Mushrooms", "Vegetables & Salads", 75, 4, 8, 3, 3, "1 cup sautéed", FoodImageHelper.TOFU_STIRFRY_URL),
            FoodItem("🥬", "Crisp Red Cabbage Slaw with Apple Cider Dressing", "Vegetables & Salads", 65, 2, 11, 2, 4, "1 cup shredded", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🥒", "Spiralized Zucchini Noodles with Basil Pesto", "Vegetables & Salads", 120, 4, 8, 9, 3, "1 plate zoodles", FoodImageHelper.ROASTED_VEGGIES_URL),
            FoodItem("🫒", "Steamed Artichoke Hearts with Lemon", "Vegetables & Salads", 60, 4, 13, 0, 7, "1 cup hearts", FoodImageHelper.ROASTED_VEGGIES_URL),

            // ==========================================
            // 7. BEVERAGES & HYDRATION (20+ items)
            // ==========================================
            FoodItem("🍵", "Ceremonial Japanese Matcha Green Tea", "Beverages & Hydration", 15, 1, 2, 0, 1, "1 bowl (200ml)", FoodImageHelper.GREEN_TEA_URL),
            FoodItem("🥥", "100% Pure Raw Coconut Water (Electrolytes)", "Beverages & Hydration", 45, 2, 9, 0, 3, "1 glass (240ml)", FoodImageHelper.GREEN_TEA_URL),
            FoodItem("🥬", "Cold-Pressed Green Detox Juice (Celery & Kale)", "Beverages & Hydration", 65, 3, 14, 0, 2, "1 bottle (300ml)", FoodImageHelper.GREEN_SMOOTHIE_URL),
            FoodItem("🍋", "Warm Lemon Water with Crushed Ginger", "Beverages & Hydration", 10, 0, 2, 0, 0, "1 mug (250ml)", FoodImageHelper.GREEN_TEA_URL),
            FoodItem("🌿", "Herbal Peppermint & Chamomile Infusion", "Beverages & Hydration", 2, 0, 0, 0, 0, "1 cup (240ml)", FoodImageHelper.GREEN_TEA_URL),
            FoodItem("🥛", "Unsweetened Vanilla Almond Milk", "Beverages & Hydration", 35, 1, 1, 3, 1, "1 glass (240ml)", FoodImageHelper.GREEK_YOGURT_URL),
            FoodItem("🍵", "Golden Turmeric Ashwagandha Moon Milk", "Beverages & Hydration", 95, 3, 8, 6, 1, "1 mug (220ml)", FoodImageHelper.TURMERIC_LENTIL_URL),
            FoodItem("🫐", "Tart Montmorency Cherry Juice (Natural Melatonin)", "Beverages & Hydration", 90, 1, 22, 0, 1, "1 glass (200ml)", FoodImageHelper.FRESH_FRUIT_URL),
            FoodItem("💧", "Hydration Mineral Water (Zero Calories)", "Beverages & Hydration", 0, 0, 0, 0, 0, "500ml bottle", FoodImageHelper.GREEN_TEA_URL),
            FoodItem("🍵", "Hibiscus Flower Iced Tea (BP Friendly)", "Beverages & Hydration", 5, 0, 1, 0, 0, "1 glass (250ml)", FoodImageHelper.GREEN_TEA_URL),

            // ==========================================
            // 8. HEALTHY FATS & SEEDS (20+ items)
            // ==========================================
            FoodItem("🥑", "Ripe Hass Avocado (Half Avocado)", "Healthy Fats", 160, 2, 9, 15, 7, "100g (1/2 avocado)", FoodImageHelper.AVOCADO_TOAST_URL),
            FoodItem("🫒", "First Cold-Pressed Extra Virgin Olive Oil", "Healthy Fats", 119, 0, 0, 14, 0, "1 tbsp (15ml)", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🥜", "Raw Organic Walnut Halves (Omega-3 ALA)", "Healthy Fats", 185, 4, 4, 18, 2, "1/4 cup (28g)", FoodImageHelper.NUTS_SEEDS_URL),
            FoodItem("🌱", "Organic Whole Chia Seeds", "Healthy Fats", 138, 5, 12, 9, 10, "2 tbsp (28g)", FoodImageHelper.CHIA_PUDDING_URL),
            FoodItem("🌱", "Golden Ground Flaxseed (Lignans)", "Healthy Fats", 110, 4, 6, 9, 6, "2 tbsp (20g)", FoodImageHelper.OATMEAL_BERRY_URL),
            FoodItem("🌱", "Shelled Raw Hemp Hearts", "Healthy Fats", 170, 10, 3, 15, 2, "3 tbsp (30g)", FoodImageHelper.NUTS_SEEDS_URL),
            FoodItem("🫙", "100% Pure Sesame Tahini Paste", "Healthy Fats", 90, 3, 3, 8, 1, "1 tbsp (15g)", FoodImageHelper.RAINBOW_SALAD_URL),
            FoodItem("🥜", "All-Natural Creamy Peanut Butter (No Sugar)", "Healthy Fats", 190, 8, 7, 16, 2, "2 tbsp (32g)", FoodImageHelper.AVOCADO_TOAST_URL),
            FoodItem("🥜", "Raw Unsalted Pistachios", "Healthy Fats", 160, 6, 8, 13, 3, "1/4 cup (30g)", FoodImageHelper.NUTS_SEEDS_URL),
            FoodItem("🥥", "Virgin Organic Coconut Oil", "Healthy Fats", 120, 0, 0, 14, 0, "1 tbsp (14ml)", FoodImageHelper.SUPERFOOD_BOWL_URL)
        )
    }

    /**
     * Search and filter helper matching name, alternative names, ingredients, region,
     * dietary classification, and nutrition criteria.
     */
    fun searchFoods(
        query: String,
        category: String = "All",
        region: String = "All Regions",
        dietaryType: String = "All Diets",
        nutritionFilter: String = "All Nutrition"
    ): List<FoodItem> {
        val q = query.trim().lowercase()
        return allFoods.filter { food ->
            val matchesCategory = category == "All" || food.category.equals(category, ignoreCase = true)
            val matchesRegion = region == "All Regions" || food.region.equals(region, ignoreCase = true)
            val matchesDiet = when (dietaryType) {
                "All Diets" -> true
                "Vegetarian" -> food.dietaryType.equals("Vegetarian", ignoreCase = true) ||
                    food.dietaryType.equals("Vegan", ignoreCase = true)
                else -> food.dietaryType.equals(dietaryType, ignoreCase = true)
            }
            val matchesNutrition = when (nutritionFilter) {
                "High Protein (14g+)" -> food.proteinGrams >= 14
                "High Fiber (6g+)" -> food.fiberGrams >= 6
                "Low Calorie (<260)" -> food.calories in 1..259
                "Millet / Low GI" -> food.tags.any {
                    it.contains("Millet", ignoreCase = true) ||
                        it.contains("Low GI", ignoreCase = true) ||
                        it.contains("Diabetic", ignoreCase = true)
                }
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                food.name.lowercase().contains(q) ||
                food.alternativeNames.lowercase().contains(q) ||
                food.ingredients.lowercase().contains(q) ||
                food.region.lowercase().contains(q) ||
                food.category.lowercase().contains(q) ||
                food.tags.any { it.lowercase().contains(q) }
            matchesCategory && matchesRegion && matchesDiet && matchesNutrition && matchesQuery
        }
    }
}
