package com.example.data

import com.example.R

object ProductCatalog {

    val items: List<CatalogProduct> = listOf(
        // --- 12 Water Purifiers ---
        CatalogProduct("pur_01", "HydroPure Crest RO+UV+UF+ALK", "HydroPure", ProductCategory.PURIFIERS, 22999, 15999, 11499, 3, 4.8, 412, "8L Storage · 15 LPH · Smart TDS", "1 Yr + 3 Free Services", 48),
        CatalogProduct("pur_02", "HydroPure Nova Copper RO+UV", "HydroPure", ProductCategory.PURIFIERS, 25499, 18499, 13200, 3, 4.9, 289, "7L Tank · Active Copper Infuser", "1 Yr Comprehensive", 32),
        CatalogProduct("pur_03", "HydroPure Glacier Under-Sink RO", "HydroPure", ProductCategory.PURIFIERS, 28999, 21999, 15800, 2, 4.7, 174, "12L Hydro-Tank · Tankless Flow", "2 Yr Warranty", 19),
        CatalogProduct("pur_04", "HydroPure Zen Compact UV+UF", "HydroPure", ProductCategory.PURIFIERS, 11999, 8299, 5950, 5, 4.5, 536, "6L Tank · Ideal TDS < 200", "1 Yr Warranty", 74),
        CatalogProduct("pur_05", "HydroPure Vertex IoT RO+MF", "HydroPure", ProductCategory.PURIFIERS, 29999, 22499, 16200, 2, 4.9, 203, "9L Tank · Live Filter Telemetry", "2 Yr Comprehensive", 25),
        CatalogProduct("pur_06", "HydroPure EcoDrop Zero-Waste RO", "HydroPure", ProductCategory.PURIFIERS, 24500, 17299, 12400, 3, 4.7, 321, "8L Tank · 70% Recovery Rate", "1 Yr Warranty", 41),
        CatalogProduct("pur_07", "HydroPure Shield Pro Wall RO", "HydroPure", ProductCategory.PURIFIERS, 18999, 13499, 9750, 4, 4.6, 618, "10L Storage · 7-Stage RO+UV", "1 Yr Warranty", 60),
        CatalogProduct("pur_08", "HydroPure Mineral+ Alkaline RO", "HydroPure", ProductCategory.PURIFIERS, 21499, 14999, 10800, 3, 4.8, 347, "8L Tank · pH 7.5–8.5 Output", "1 Yr Warranty", 53),
        CatalogProduct("pur_09", "HydroPure Titan 25 LPH Commercial", "HydroPure", ProductCategory.PURIFIERS, 36999, 27999, 20500, 2, 4.7, 128, "25 LPH · Office & Cafe Ready", "1 Yr On-Site", 16),
        CatalogProduct("pur_10", "HydroPure Titan 50 LPH Heavy RO", "HydroPure", ProductCategory.PURIFIERS, 54999, 42999, 31900, 1, 4.8, 94, "50 LPH · Dual Membrane Skid", "1 Yr On-Site", 10),
        CatalogProduct("pur_11", "HydroPure Gravity Ceramic 20L", "HydroPure", ProductCategory.PURIFIERS, 4499, 2999, 2050, 10, 4.4, 712, "20L Non-Electric · Carbon+UF", "6 Mo Warranty", 120),
        CatalogProduct("pur_12", "HydroPure Aura Stainless RO+UV", "HydroPure", ProductCategory.PURIFIERS, 31999, 24499, 17900, 2, 4.9, 165, "8L 304 SS Tank · Hot+Ambient", "2 Yr Warranty", 22),

        // --- 10 Water Dispensers ---
        CatalogProduct("dsp_01", "FrostLine Hot & Cold Floor Dispenser", "FrostLine", ProductCategory.DISPENSERS, 15999, 11499, 8250, 3, 4.7, 295, "3L Cold · 5L Hot · Child Lock", "1 Yr Compressor", 37),
        CatalogProduct("dsp_02", "FrostLine Countertop Touch Dispenser", "FrostLine", ProductCategory.DISPENSERS, 12499, 8999, 6450, 4, 4.6, 218, "Compact · Hot/Cold/Ambient", "1 Yr Warranty", 44),
        CatalogProduct("dsp_03", "FrostLine Bottom-Load SS Dispenser", "FrostLine", ProductCategory.DISPENSERS, 19499, 14499, 10600, 2, 4.8, 163, "Hidden Jar Bay · Steel Body", "1 Yr Warranty", 24),
        CatalogProduct("dsp_04", "HydroPure Built-In RO Dispenser 40L", "HydroPure", ProductCategory.DISPENSERS, 34999, 26999, 19800, 1, 4.7, 89, "Direct Plumbed · Integrated RO", "1 Yr On-Site", 14),
        CatalogProduct("dsp_05", "HydroBar Glass-Front Office Dispenser", "HydroBar", ProductCategory.DISPENSERS, 22999, 16999, 12400, 2, 4.8, 112, "3 Taps · LED Drip Tray · 304 SS", "1 Yr Warranty", 20),
        CatalogProduct("dsp_06", "ThermoTap Instant Hot Water Dock", "ThermoTap", ProductCategory.DISPENSERS, 9999, 6999, 4900, 5, 4.5, 276, "3-Sec Heat · 45°/85°/98°C", "1 Yr Warranty", 58),
        CatalogProduct("dsp_07", "ChillaFlow 60L SS Water Cooler", "ChillaFlow", ProductCategory.DISPENSERS, 39999, 31499, 23200, 1, 4.7, 74, "Dual Faucet · School & Factory", "1 Yr Compressor", 9),
        CatalogProduct("dsp_08", "PureDesk Mini Table Dispenser", "FrostLine", ProductCategory.DISPENSERS, 5999, 3999, 2750, 8, 4.3, 419, "Cooling + Ambient · Low Noise", "6 Mo Warranty", 80),
        CatalogProduct("dsp_09", "HydroBar Spark Carbonated Dispenser", "HydroBar", ProductCategory.DISPENSERS, 44999, 34999, 25900, 1, 4.8, 52, "Chilled Still + Sparkling", "1 Yr Warranty", 7),
        CatalogProduct("dsp_10", "FrostLine Eco Cabinet Dispenser", "FrostLine", ProductCategory.DISPENSERS, 14499, 10299, 7350, 4, 4.5, 198, "15L Storage Base · R134a", "1 Yr Warranty", 33),

        // --- 10 Booster Pumps ---
        CatalogProduct("pmp_01", "AquaForce 75 GPD Diaphragm Pump", "AquaForce", ProductCategory.PUMPS, 2499, 1699, 1080, 10, 4.7, 624, "24V DC · 125 PSI Bypass", "6 Mo Warranty", 140),
        CatalogProduct("pmp_02", "AquaForce 100 GPD Heavy Booster", "AquaForce", ProductCategory.PUMPS, 2999, 2099, 1360, 10, 4.8, 511, "24V DC · Quiet Copper Coil", "1 Yr Warranty", 118),
        CatalogProduct("pmp_03", "AquaForce 150 GPD Pro Pump", "AquaForce", ProductCategory.PUMPS, 3899, 2699, 1790, 6, 4.7, 238, "24V DC · High-TDS Homes", "1 Yr Warranty", 64),
        CatalogProduct("pmp_04", "AquaForce 300 GPD Commercial Pump", "AquaForce", ProductCategory.PUMPS, 5999, 4399, 2980, 4, 4.8, 146, "24V DC · 3.2 LPM Open Flow", "1 Yr Warranty", 42),
        CatalogProduct("pmp_05", "AquaForce 400 GPD Twin-Head Pump", "AquaForce", ProductCategory.PUMPS, 7999, 5799, 3950, 3, 4.9, 91, "36V DC · Dual Chamber Skid", "1 Yr Warranty", 25),
        CatalogProduct("pmp_06", "SilentFlow 100 GPD Low-Vibration", "SilentFlow", ProductCategory.PUMPS, 3499, 2499, 1620, 8, 4.8, 304, "38 dBA · Rubber Mounts Incl.", "1 Yr Warranty", 76),
        CatalogProduct("pmp_07", "HydroDrive 75 GPD Self-Priming", "HydroDrive", ProductCategory.PUMPS, 2699, 1849, 1190, 10, 4.6, 287, "24V DC · Suction Lift 2m", "6 Mo Warranty", 95),
        CatalogProduct("pmp_08", "HydroDrive Brass-Port 100 GPD", "HydroDrive", ProductCategory.PUMPS, 3599, 2599, 1710, 6, 4.7, 172, "Brass 3/8\" Threads · Sealed", "1 Yr Warranty", 54),
        CatalogProduct("pmp_09", "VoltMax 24V 2.5A SMPS Pump Kit", "VoltMax", ProductCategory.PUMPS, 3999, 2799, 1890, 6, 4.6, 213, "100 GPD Pump + Power Adapter", "6 Mo Warranty", 60),
        CatalogProduct("pmp_10", "AquaForce 500 GPD Skid Booster", "AquaForce", ProductCategory.PUMPS, 11499, 8699, 6100, 2, 4.8, 63, "48V DC · Continuous Duty", "1 Yr Warranty", 18),

        // --- 12 Filters & Membranes ---
        CatalogProduct("flt_01", "5 Micron Spun PP Sediment (Pack of 4)", "HydroPure", ProductCategory.FILTERS, 999, 649, 360, 20, 4.7, 1240, "10\" Universal Pre-Filter", "Consumable", 420),
        CatalogProduct("flt_02", "Pleated Washable Sediment 10\"", "HydroPure", ProductCategory.FILTERS, 799, 499, 280, 15, 4.6, 538, "Reusable 5 Micron · High Dirt", "Consumable", 260),
        CatalogProduct("flt_03", "Activated Carbon Block CTO 10\"", "HydroPure", ProductCategory.FILTERS, 899, 549, 310, 20, 4.8, 842, "Chlorine & Odor Removal", "Consumable", 310),
        CatalogProduct("flt_04", "Inline Granular Carbon GAC Filter", "HydroPure", ProductCategory.FILTERS, 749, 469, 265, 20, 4.6, 465, "1/4\" Quick Push-Fit", "Consumable", 290),
        CatalogProduct("flt_05", "HydroPure 75 GPD RO Membrane", "HydroPure", ProductCategory.FILTERS, 2199, 1499, 890, 10, 4.8, 976, "Up to 2500 ppm TDS · 96% Rej.", "6 Mo Pro-Rata", 180),
        CatalogProduct("flt_06", "HydroPure 100 GPD Hi-Flow Membrane", "HydroPure", ProductCategory.FILTERS, 2699, 1899, 1160, 10, 4.9, 654, "Up to 3000 ppm TDS · 15 LPH", "6 Mo Pro-Rata", 150),
        CatalogProduct("flt_07", "Alkaline Mineral Boost Cartridge", "HydroPure", ProductCategory.FILTERS, 1299, 849, 490, 15, 4.7, 421, "Raises pH + Ca/Mg Trace", "Consumable", 195),
        CatalogProduct("flt_08", "Active Copper + Zinc Post-Filter", "HydroPure", ProductCategory.FILTERS, 1399, 929, 540, 15, 4.7, 389, "Balanced Mineral Infusion", "Consumable", 172),
        CatalogProduct("flt_09", "Hollow Fiber UF Membrane 0.01µm", "HydroPure", ProductCategory.FILTERS, 1199, 799, 450, 15, 4.6, 307, "Bacteria/Cyst Barrier", "Consumable", 160),
        CatalogProduct("flt_10", "Annual Complete 5-Stage Service Kit", "HydroPure", ProductCategory.FILTERS, 4499, 2999, 1890, 5, 4.9, 812, "Sed+PreC+PostC+RO+Mineral", "Genuine Seal", 110),
        CatalogProduct("flt_11", "400 GPD Commercial RO Membrane", "HydroPure", ProductCategory.FILTERS, 6999, 4999, 3450, 3, 4.8, 129, "3013 Housing Fit · High Output", "6 Mo Pro-Rata", 38),
        CatalogProduct("flt_12", "Post-Carbon Taste Enhancer Inline", "HydroPure", ProductCategory.FILTERS, 599, 389, 215, 25, 4.5, 514, "Coconut Shell Carbon · Sweet", "Consumable", 340),

        // --- 10 Spare Parts & Accessories ---
        CatalogProduct("spr_01", "24V 2.5A RO SMPS Power Adapter", "VoltMax", ProductCategory.SPARES, 999, 649, 380, 15, 4.6, 682, "Surge Protected · DC Jack", "6 Mo Warranty", 220),
        CatalogProduct("spr_02", "11W UV Lamp Quartz Glass Barrel", "HydroPure", ProductCategory.SPARES, 1599, 1099, 690, 10, 4.7, 294, "Philips-Grade Tube + Choke", "6 Mo Warranty", 130),
        CatalogProduct("spr_03", "24V DC Solenoid Valve (SV 1/4\")", "AquaForce", ProductCategory.SPARES, 549, 349, 195, 25, 4.6, 448, "Brass Seat · Leak-Free Auto", "3 Mo Warranty", 280),
        CatalogProduct("spr_04", "Auto Float Level Switch Kit", "HydroPure", ProductCategory.SPARES, 399, 249, 130, 30, 4.5, 521, "High-Cycle Microswitch", "3 Mo Warranty", 360),
        CatalogProduct("spr_05", "Food-Grade 1/4\" RO Pipe (15m Roll)", "HydroPure", ProductCategory.SPARES, 499, 329, 180, 20, 4.8, 790, "BPA-Free LLDPE White Tube", "Consumable", 310),
        CatalogProduct("spr_06", "10\" Clear Pre-Filter Housing + Key", "HydroPure", ProductCategory.SPARES, 899, 599, 345, 15, 4.7, 412, "Double O-Ring · 3/8\" Ports", "6 Mo Warranty", 185),
        CatalogProduct("spr_07", "Digital Pocket TDS + EC Meter", "AquaSense", ProductCategory.SPARES, 799, 499, 275, 20, 4.8, 1105, "0–9990 ppm · Auto Hold + Temp", "6 Mo Warranty", 240),
        CatalogProduct("spr_08", "Stainless Steel Gooseneck Faucet", "HydroPure", ProductCategory.SPARES, 1499, 999, 610, 10, 4.8, 267, "304 SS · 360° Swivel Lever", "1 Yr Warranty", 96),
        CatalogProduct("spr_09", "Quick-Connect Elbow & Tee Kit (20pc)", "HydroPure", ProductCategory.SPARES, 599, 379, 210, 20, 4.6, 384, "1/4\" Push-Fit + Lock Clips", "Consumable", 275),
        CatalogProduct("spr_10", "Low & High Pressure Switch Pair", "AquaForce", ProductCategory.SPARES, 699, 449, 260, 15, 4.6, 219, "LPS + HPS Cutoff Protection", "3 Mo Warranty", 155)
    )

    fun drawableFor(category: ProductCategory): Int = when (category) {
        ProductCategory.PURIFIERS -> R.drawable.img_cat_purifier
        ProductCategory.DISPENSERS -> R.drawable.img_cat_dispenser
        ProductCategory.PUMPS -> R.drawable.img_cat_pump
        ProductCategory.FILTERS -> R.drawable.img_cat_filter
        ProductCategory.SPARES -> R.drawable.img_cat_filter
        ProductCategory.ALL -> R.drawable.img_cat_purifier
    }

    fun drawableFor(categoryName: String): Int =
        drawableFor(ProductCategory.entries.firstOrNull { it.name == categoryName } ?: ProductCategory.PURIFIERS)

    fun byId(id: String): CatalogProduct? = items.firstOrNull { it.id == id }
}

fun formatInr(amount: Long): String {
    val digits = amount.toString()
    if (digits.length <= 3) return "₹$digits"
    val lastThree = digits.takeLast(3)
    var remaining = digits.dropLast(3)
    val parts = mutableListOf<String>()
    while (remaining.length > 2) {
        parts.add(0, remaining.takeLast(2))
        remaining = remaining.dropLast(2)
    }
    if (remaining.isNotEmpty()) parts.add(0, remaining)
    return "₹${parts.joinToString(",")},$lastThree"
}

fun formatInr(amount: Int): String = formatInr(amount.toLong())
