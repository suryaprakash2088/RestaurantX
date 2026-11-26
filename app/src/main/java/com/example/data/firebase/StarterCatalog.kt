package com.example.data.firebase

import com.example.domain.model.Coupon
import com.example.domain.model.DiningTable
import com.example.domain.model.MenuItem
import com.example.domain.model.MenuOption
import com.example.domain.model.Restaurant

object StarterCatalog {
    val restaurants: List<Restaurant> = listOf(
        Restaurant(
            id = "rest_saffron_ember",
            name = "Saffron & Ember",
            tagline = "Royal dum biryanis, charcoal tandoor & heirloom curries",
            cuisines = listOf("North Indian", "Mughlai", "Biryani"),
            rating = 4.8,
            reviewCount = 428,
            deliveryTimeMins = 28,
            priceForTwo = 1200,
            minOrderAmount = 249,
            imageKey = "hero_feast",
            branchName = "Indiranagar Flagship",
            branchAddress = "100 Feet Road, HAL 2nd Stage, Indiranagar",
            openingHours = "11:00 AM - 11:30 PM",
            status = "ACTIVE",
            supportsDelivery = true,
            supportsTakeaway = true,
            supportsDineIn = true,
            featured = true
        ),
        Restaurant(
            id = "rest_forno_vero",
            name = "Forno Vero Bistro",
            tagline = "72-hour sourdough Neapolitan pizzas & handmade pasta",
            cuisines = listOf("Italian", "Wood-Fired Pizza", "Continental"),
            rating = 4.7,
            reviewCount = 312,
            deliveryTimeMins = 24,
            priceForTwo = 1400,
            minOrderAmount = 299,
            imageKey = "woodfired_pizza",
            branchName = "Koramangala 4th Block",
            branchAddress = "80 Feet Road, Koramangala 4th Block",
            openingHours = "11:30 AM - 11:00 PM",
            status = "ACTIVE",
            supportsDelivery = true,
            supportsTakeaway = true,
            supportsDineIn = true,
            featured = true
        ),
        Restaurant(
            id = "rest_malabar_coast",
            name = "Malabar Coast Kitchen",
            tagline = "Coastal spices, crisp appams & coconut milk stews",
            cuisines = listOf("South Indian", "Coastal", "Seafood"),
            rating = 4.6,
            reviewCount = 245,
            deliveryTimeMins = 32,
            priceForTwo = 950,
            minOrderAmount = 199,
            imageKey = "curry_biryani",
            branchName = "Jayanagar Terrace",
            branchAddress = "11th Main Road, 4th Block, Jayanagar",
            openingHours = "10:30 AM - 10:45 PM",
            status = "ACTIVE",
            supportsDelivery = true,
            supportsTakeaway = true,
            supportsDineIn = true,
            featured = false
        ),
        Restaurant(
            id = "rest_velvet_chai",
            name = "Velvet & Chai Patisserie",
            tagline = "Artisanal tarts, gelato & small-batch spiced coolers",
            cuisines = listOf("Desserts", "Cafe", "Beverages"),
            rating = 4.9,
            reviewCount = 518,
            deliveryTimeMins = 20,
            priceForTwo = 650,
            minOrderAmount = 149,
            imageKey = "dessert_drink",
            branchName = "Lavelle Road Courtyard",
            branchAddress = "24 Lavelle Road, Shanthala Nagar",
            openingHours = "9:00 AM - 11:30 PM",
            status = "ACTIVE",
            supportsDelivery = true,
            supportsTakeaway = true,
            supportsDineIn = true,
            featured = true
        )
    )

    val menuItems: List<MenuItem> = listOf(
        // Saffron & Ember
        MenuItem(
            id = "item_awadhi_biryani",
            restaurantId = "rest_saffron_ember",
            restaurantName = "Saffron & Ember",
            category = "Signature Biryanis",
            name = "Awadhi Saffron Dum Biryani",
            description = "Aged basmati rice slow-sealed in a clay handi with saffron milk, caramelized onions, and fragrant whole spices.",
            basePrice = 440.0,
            dietaryTag = "NON_VEG",
            spicyLevel = "MEDIUM",
            prepMinutes = 22,
            imageKey = "curry_biryani",
            available = true,
            popular = true,
            variants = listOf(
                MenuOption("Regular Handi", 0.0, "Portion", true),
                MenuOption("Jumbo Sharing Handi", 260.0, "Portion", true)
            ),
            modifiers = listOf(
                MenuOption("Burhani Garlic Raita", 45.0, "Accompaniments", false),
                MenuOption("Mirchi Ka Salan", 55.0, "Accompaniments", false),
                MenuOption("Extra Saffron Ghee Drizzle", 40.0, "Add-ons", false)
            )
        ),
        MenuItem(
            id = "item_paneer_tikka_masala",
            restaurantId = "rest_saffron_ember",
            restaurantName = "Saffron & Ember",
            category = "Tandoor & Curries",
            name = "Charred Paneer Butter Masala",
            description = "Tandoor-charred malai paneer simmered in velvety San Marzano tomato-cashew gravy finished with kasuri methi.",
            basePrice = 380.0,
            dietaryTag = "VEG",
            spicyLevel = "MILD",
            prepMinutes = 18,
            imageKey = "curry_biryani",
            available = true,
            popular = true,
            variants = listOf(
                MenuOption("Bowl (Serves 1-2)", 0.0, "Portion", true),
                MenuOption("Family Pot (Serves 3-4)", 220.0, "Portion", true)
            ),
            modifiers = listOf(
                MenuOption("Garlic Butter Naan", 75.0, "Breads", false),
                MenuOption("Truffle Lachha Paratha", 95.0, "Breads", false)
            )
        ),
        MenuItem(
            id = "item_tandoori_platter",
            restaurantId = "rest_saffron_ember",
            restaurantName = "Saffron & Ember",
            category = "Tandoor & Curries",
            name = "Royal Ember Kebab Platter",
            description = "Assortment of smoky malai tikka, seekh skewers, and herb-marinated grilled vegetables with mint-yogurt chutney.",
            basePrice = 590.0,
            dietaryTag = "NON_VEG",
            spicyLevel = "HOT",
            prepMinutes = 24,
            imageKey = "hero_feast",
            available = true,
            popular = false,
            variants = listOf(
                MenuOption("Standard (8 pcs)", 0.0, "Portion", true),
                MenuOption("Grand Feast (14 pcs)", 340.0, "Portion", true)
            ),
            modifiers = listOf(
                MenuOption("Extra Mint Chutney", 25.0, "Dips", false),
                MenuOption("Pickled Onions & Lemon", 20.0, "Dips", false)
            )
        ),
        MenuItem(
            id = "item_subz_dum_biryani",
            restaurantId = "rest_saffron_ember",
            restaurantName = "Saffron & Ember",
            category = "Signature Biryanis",
            name = "Subz Zafrani Dum Biryani",
            description = "Seasonal root vegetables, baby potatoes, and paneer slow-cooked with rose water, mint, and toasted cashews.",
            basePrice = 360.0,
            dietaryTag = "VEG",
            spicyLevel = "MILD",
            prepMinutes = 20,
            imageKey = "curry_biryani",
            available = true,
            popular = false,
            variants = listOf(
                MenuOption("Regular Handi", 0.0, "Portion", true),
                MenuOption("Family Handi", 210.0, "Portion", true)
            ),
            modifiers = listOf(
                MenuOption("Cucumber Boondi Raita", 40.0, "Accompaniments", false)
            )
        ),

        // Forno Vero Bistro
        MenuItem(
            id = "item_burrata_margherita",
            restaurantId = "rest_forno_vero",
            restaurantName = "Forno Vero Bistro",
            category = "Wood-Fired Pizzas",
            name = "Truffle Burrata Margherita",
            description = "Blistered 72-hour sourdough crust topped with crushed plum tomatoes, creamy pugliese burrata, and cold-pressed basil oil.",
            basePrice = 495.0,
            dietaryTag = "VEG",
            spicyLevel = "MILD",
            prepMinutes = 16,
            imageKey = "woodfired_pizza",
            available = true,
            popular = true,
            variants = listOf(
                MenuOption("10-inch Classic", 0.0, "Size", true),
                MenuOption("13-inch Artisanal", 180.0, "Size", true)
            ),
            modifiers = listOf(
                MenuOption("Chili Honey Drizzle", 45.0, "Finishing", false),
                MenuOption("Roasted Garlic Dip", 50.0, "Finishing", false),
                MenuOption("Extra Fresh Burrata", 140.0, "Toppings", false)
            )
        ),
        MenuItem(
            id = "item_diavola_pepperoni",
            restaurantId = "rest_forno_vero",
            restaurantName = "Forno Vero Bistro",
            category = "Wood-Fired Pizzas",
            name = "Smoked Pepperoni Diavola",
            description = "Crisp cupped pepperoni, Calabrian chili oil, aged fior di latte, and wild oregano baked at 450°C.",
            basePrice = 560.0,
            dietaryTag = "NON_VEG",
            spicyLevel = "HOT",
            prepMinutes = 16,
            imageKey = "woodfired_pizza",
            available = true,
            popular = true,
            variants = listOf(
                MenuOption("10-inch Classic", 0.0, "Size", true),
                MenuOption("13-inch Artisanal", 190.0, "Size", true)
            ),
            modifiers = listOf(
                MenuOption("Hot Honey Glaze", 50.0, "Finishing", false),
                MenuOption("Parmesan Dip", 55.0, "Finishing", false)
            )
        ),
        MenuItem(
            id = "item_pesto_gnocchi",
            restaurantId = "rest_forno_vero",
            restaurantName = "Forno Vero Bistro",
            category = "Handmade Pastas",
            name = "Genovese Basil Pesto Gnocchi",
            description = "Pillow-soft potato gnocchi tossed in toasted pine-nut basil pesto with confit cherry tomatoes.",
            basePrice = 430.0,
            dietaryTag = "VEG",
            spicyLevel = "MILD",
            prepMinutes = 18,
            imageKey = "woodfired_pizza",
            available = true,
            popular = false,
            variants = listOf(
                MenuOption("Individual Bowl", 0.0, "Portion", true)
            ),
            modifiers = listOf(
                MenuOption("Charred Garlic Focaccia", 95.0, "Sides", false)
            )
        ),

        // Malabar Coast Kitchen
        MenuItem(
            id = "item_malabar_moilee",
            restaurantId = "rest_malabar_coast",
            restaurantName = "Malabar Coast Kitchen",
            category = "Coastal Curries",
            name = "Malabar Coconut Moilee & Appam",
            description = "Gentle turmeric-ginger coconut milk stew served with two lace-edged fermented rice appams.",
            basePrice = 460.0,
            dietaryTag = "NON_VEG",
            spicyLevel = "MILD",
            prepMinutes = 22,
            imageKey = "curry_biryani",
            available = true,
            popular = true,
            variants = listOf(
                MenuOption("With 2 Appams", 0.0, "Combo", true),
                MenuOption("With Red Matta Rice", 30.0, "Combo", true)
            ),
            modifiers = listOf(
                MenuOption("Extra Crisp Appam", 55.0, "Add-ons", false),
                MenuOption("Roasted Curry Leaf Oil", 30.0, "Add-ons", false)
            )
        ),
        MenuItem(
            id = "item_vegetable_stew_vegan",
            restaurantId = "rest_malabar_coast",
            restaurantName = "Malabar Coast Kitchen",
            category = "Coastal Curries",
            name = "Kochi Plant-Based Ishtu & Idiyappam",
            description = "100% plant-based spiced coconut stew with string hoppers, cracked black pepper, and curry leaves.",
            basePrice = 330.0,
            dietaryTag = "VEGAN",
            spicyLevel = "MILD",
            prepMinutes = 18,
            imageKey = "hero_feast",
            available = true,
            popular = false,
            variants = listOf(
                MenuOption("Standard Platter", 0.0, "Combo", true)
            ),
            modifiers = listOf(
                MenuOption("Coconut Chammanthi", 35.0, "Sides", false)
            )
        ),

        // Velvet & Chai Patisserie
        MenuItem(
            id = "item_hazelnut_tart",
            restaurantId = "rest_velvet_chai",
            restaurantName = "Velvet & Chai Patisserie",
            category = "Artisan Desserts",
            name = "Warm Dark Chocolate Hazelnut Tart",
            description = "70% single-origin ganache in toasted hazelnut sablé crust paired with Madagascar vanilla bean gelato.",
            basePrice = 320.0,
            dietaryTag = "VEG",
            spicyLevel = "MILD",
            prepMinutes = 12,
            imageKey = "dessert_drink",
            available = true,
            popular = true,
            variants = listOf(
                MenuOption("Single Tart + Gelato", 0.0, "Serving", true),
                MenuOption("Box of 2 Tarts", 260.0, "Serving", true)
            ),
            modifiers = listOf(
                MenuOption("Salted Caramel Drizzle", 40.0, "Toppings", false),
                MenuOption("Extra Gelato Scoop", 95.0, "Toppings", false)
            )
        ),
        MenuItem(
            id = "item_rosemary_citrus_cooler",
            restaurantId = "rest_velvet_chai",
            restaurantName = "Velvet & Chai Patisserie",
            category = "Craft Beverages",
            name = "Spiced Rosemary Citrus Cooler",
            description = "Cold-pressed blood orange, Gondhoraj lime, crushed cardamom, and sparkling tonic over hand-cut ice.",
            basePrice = 195.0,
            dietaryTag = "VEGAN",
            spicyLevel = "MILD",
            prepMinutes = 8,
            imageKey = "dessert_drink",
            available = true,
            popular = true,
            variants = listOf(
                MenuOption("Tall Glass (350ml)", 0.0, "Size", true),
                MenuOption("Carafe (750ml)", 170.0, "Size", true)
            ),
            modifiers = listOf(
                MenuOption("Zero Sugar Syrup", 0.0, "Sweetness", false)
            )
        )
    )

    val coupons: List<Coupon> = listOf(
        Coupon(
            id = "coupon_feast20",
            code = "FEAST20",
            title = "20% Off Orders Above ₹499",
            description = "Enjoy 20% off up to ₹180 across all partner kitchens today.",
            discountType = "PERCENT",
            discountValue = 20.0,
            maxDiscount = 180.0,
            minOrder = 499.0,
            restaurantId = "",
            active = true,
            validUntilLabel = "Valid till Sunday"
        ),
        Coupon(
            id = "coupon_welcome120",
            code = "WELCOME120",
            title = "Flat ₹120 Off First Feast",
            description = "Flat ₹120 instant savings on orders of ₹399 or more.",
            discountType = "FLAT",
            discountValue = 120.0,
            maxDiscount = 120.0,
            minOrder = 399.0,
            restaurantId = "",
            active = true,
            validUntilLabel = "Limited Time"
        ),
        Coupon(
            id = "coupon_pizza150",
            code = "FORNO150",
            title = "₹150 Off Wood-Fired Pizzas",
            description = "Exclusive ₹150 discount at Forno Vero Bistro above ₹699.",
            discountType = "FLAT",
            discountValue = 150.0,
            maxDiscount = 150.0,
            minOrder = 699.0,
            restaurantId = "rest_forno_vero",
            active = true,
            validUntilLabel = "Valid all week"
        )
    )

    val diningTables: List<DiningTable> = restaurants.flatMap { rest ->
        val prefix = rest.id.removePrefix("rest_").take(8)
        listOf(
            DiningTable("${prefix}_t01", rest.id, rest.name, "T-01", "INDOOR", 2, "AVAILABLE", 0, 0),
            DiningTable("${prefix}_t02", rest.id, rest.name, "T-02", "INDOOR", 4, "OCCUPIED", 0, 1, "TBL-2104", "Aarav M."),
            DiningTable("${prefix}_t03", rest.id, rest.name, "T-03", "INDOOR", 4, "BOOKED", 0, 2, "TBL-2189", "Priya S."),
            DiningTable("${prefix}_t04", rest.id, rest.name, "T-04", "INDOOR", 6, "AVAILABLE", 0, 3),
            DiningTable("${prefix}_b01", rest.id, rest.name, "B-01", "BOOTH", 4, "OCCUPIED", 1, 0, "TBL-2112", "Rohan K."),
            DiningTable("${prefix}_b02", rest.id, rest.name, "B-02", "BOOTH", 4, "AVAILABLE", 1, 1),
            DiningTable("${prefix}_b03", rest.id, rest.name, "B-03", "BOOTH", 6, "BOOKED", 1, 2, "TBL-2201", "Meera N."),
            DiningTable("${prefix}_b04", rest.id, rest.name, "B-04", "BOOTH", 2, "AVAILABLE", 1, 3),
            DiningTable("${prefix}_r01", rest.id, rest.name, "R-01", "ROOFTOP", 4, "AVAILABLE", 2, 0),
            DiningTable("${prefix}_r02", rest.id, rest.name, "R-02", "ROOFTOP", 4, "BOOKED", 2, 1, "TBL-2240", "Kabir V."),
            DiningTable("${prefix}_r03", rest.id, rest.name, "R-03", "ROOFTOP", 6, "OCCUPIED", 2, 2, "TBL-2145", "Ananya D."),
            DiningTable("${prefix}_p01", rest.id, rest.name, "P-01", "PRIVATE", 10, "AVAILABLE", 2, 3)
        )
    }

    data class DishNutritionAndIngredients(
        val ingredients: List<String>,
        val caloriesKcal: Int,
        val proteinGrams: Int,
        val carbsGrams: Int,
        val fatGrams: Int,
        val fiberGrams: Int,
        val allergens: List<String>
    )

    private val dishDetailsById: Map<String, DishNutritionAndIngredients> = mapOf(
        "item_awadhi_biryani" to DishNutritionAndIngredients(
            ingredients = listOf("Aged Basmati Rice", "Kashmiri Saffron", "Caramelized Onions", "Clarified Butter (Ghee)", "Fresh Mint", "Whole Garam Masala"),
            caloriesKcal = 680,
            proteinGrams = 34,
            carbsGrams = 72,
            fatGrams = 26,
            fiberGrams = 4,
            allergens = listOf("Dairy")
        ),
        "item_paneer_tikka_masala" to DishNutritionAndIngredients(
            ingredients = listOf("Artisan Malai Paneer", "San Marzano Tomatoes", "Roasted Cashews", "Kasuri Methi", "Ginger-Garlic Paste", "Cultured Butter"),
            caloriesKcal = 560,
            proteinGrams = 24,
            carbsGrams = 28,
            fatGrams = 38,
            fiberGrams = 5,
            allergens = listOf("Dairy", "Tree Nuts")
        ),
        "item_tandoori_platter" to DishNutritionAndIngredients(
            ingredients = listOf("Hung Curd Marinade", "Smoked Paprika", "Charred Bell Peppers", "Fresh Coriander", "Chaat Masala", "Lemon Juice"),
            caloriesKcal = 590,
            proteinGrams = 46,
            carbsGrams = 18,
            fatGrams = 35,
            fiberGrams = 4,
            allergens = listOf("Dairy")
        ),
        "item_subz_dum_biryani" to DishNutritionAndIngredients(
            ingredients = listOf("Basmati Rice", "Seasonal Root Vegetables", "Baby Potatoes", "Toasted Cashews", "Rose Water", "Saffron Threads"),
            caloriesKcal = 520,
            proteinGrams = 15,
            carbsGrams = 74,
            fatGrams = 18,
            fiberGrams = 7,
            allergens = listOf("Dairy", "Tree Nuts")
        ),
        "item_burrata_margherita" to DishNutritionAndIngredients(
            ingredients = listOf("72h Sourdough Flour", "Crushed Plum Tomatoes", "Pugliese Burrata", "Sweet Basil Leaves", "Cold-Pressed Olive Oil", "Sea Salt"),
            caloriesKcal = 640,
            proteinGrams = 26,
            carbsGrams = 68,
            fatGrams = 28,
            fiberGrams = 4,
            allergens = listOf("Gluten", "Dairy")
        ),
        "item_diavola_pepperoni" to DishNutritionAndIngredients(
            ingredients = listOf("Sourdough Crust", "Smoked Pepperoni", "Calabrian Chili Oil", "Fior di Latte Mozzarella", "Tomato Passata", "Wild Oregano"),
            caloriesKcal = 730,
            proteinGrams = 32,
            carbsGrams = 66,
            fatGrams = 36,
            fiberGrams = 3,
            allergens = listOf("Gluten", "Dairy")
        ),
        "item_pesto_gnocchi" to DishNutritionAndIngredients(
            ingredients = listOf("Yukon Potato Gnocchi", "Sweet Genovese Basil", "Toasted Pine Nuts", "Parmigiano Reggiano", "Confit Cherry Tomatoes", "Extra Virgin Olive Oil"),
            caloriesKcal = 580,
            proteinGrams = 18,
            carbsGrams = 64,
            fatGrams = 27,
            fiberGrams = 5,
            allergens = listOf("Gluten", "Dairy", "Tree Nuts")
        ),
        "item_malabar_moilee" to DishNutritionAndIngredients(
            ingredients = listOf("First-Press Coconut Milk", "Turmeric Root", "Fresh Curry Leaves", "Malabar Black Pepper", "Fermented Rice Appam", "Ginger Juliennes"),
            caloriesKcal = 540,
            proteinGrams = 29,
            carbsGrams = 52,
            fatGrams = 24,
            fiberGrams = 4,
            allergens = listOf("Seafood")
        ),
        "item_vegetable_stew_vegan" to DishNutritionAndIngredients(
            ingredients = listOf("Coconut Milk", "Idiyappam Rice Strings", "Green Peas", "Carrots & Beans", "Whole Cloves", "Curry Leaves"),
            caloriesKcal = 430,
            proteinGrams = 11,
            carbsGrams = 62,
            fatGrams = 15,
            fiberGrams = 8,
            allergens = emptyList()
        ),
        "item_hazelnut_tart" to DishNutritionAndIngredients(
            ingredients = listOf("70% Single-Origin Dark Chocolate", "Piedmont Hazelnuts", "Butter Sablé Pastry", "Madagascar Vanilla Gelato", "Sea Salt Flakes"),
            caloriesKcal = 490,
            proteinGrams = 8,
            carbsGrams = 48,
            fatGrams = 30,
            fiberGrams = 5,
            allergens = listOf("Gluten", "Dairy", "Tree Nuts")
        ),
        "item_rosemary_citrus_cooler" to DishNutritionAndIngredients(
            ingredients = listOf("Cold-Pressed Blood Orange", "Gondhoraj Lime", "Fresh Rosemary Sprig", "Crushed Green Cardamom", "Sparkling Mineral Water"),
            caloriesKcal = 110,
            proteinGrams = 1,
            carbsGrams = 26,
            fatGrams = 0,
            fiberGrams = 1,
            allergens = emptyList()
        )
    )

    fun detailsFor(item: MenuItem): DishNutritionAndIngredients {
        return dishDetailsById[item.id] ?: DishNutritionAndIngredients(
            ingredients = listOf(
                "Chef-Selected Seasonal Produce",
                "House Spice Blend",
                "Cold-Pressed Culinary Oil",
                "Fresh Herb Garnish"
            ),
            caloriesKcal = if (item.dietaryTag == "VEGAN") 420 else 540,
            proteinGrams = if (item.dietaryTag == "NON_VEG") 28 else 16,
            carbsGrams = 52,
            fatGrams = 20,
            fiberGrams = 5,
            allergens = if (item.dietaryTag == "VEGAN") emptyList() else listOf("Check kitchen allergen notes")
        )
    }
}
