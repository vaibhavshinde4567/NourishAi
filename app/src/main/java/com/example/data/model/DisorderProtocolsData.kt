package com.example.data.model

object DisorderProtocolsData {
    val protocols: List<DisorderProtocol> = listOf(
        // 1. Type 2 Diabetes & Prediabetes
        DisorderProtocol(
            id = "dis_t2_diabetes",
            name = "Type 2 Diabetes & Prediabetes",
            category = "Metabolic",
            subtitle = "Insulin Resistance, Impaired Fasting Glucose & Glycemic Spikes",
            emergencyThreshold = "Blood Glucose > 250 mg/dL (Hyperglycemia) or < 70 mg/dL (Hypoglycemia)",
            crisisActionPlan = listOf(
                "If > 250 mg/dL: Drink 500ml-750ml plain water immediately to flush renal glucose.",
                "Perform 15-minute gentle indoor walk to trigger GLUT4 non-insulin muscle glucose uptake.",
                "Zero carbs until numbers trend downwards; re-test in 30 minutes.",
                "If < 70 mg/dL: Follow Rule of 15 immediately (15g fast carbs, wait 15 mins, re-test)."
            ),
            safeBiomarkerRange = "Fasting: 70 - 99 mg/dL | Post-Meal (2h): < 140 mg/dL | HbA1c: < 5.7% (Prediabetes: 5.7-6.4%)",
            clinicalDos = listOf(
                "Practice Meal Sequencing: 1) Fiber/Greens first, 2) Protein & Fat second, 3) Complex Carbs last.",
                "Take a 10-15 minute walk within 30 minutes after major meals.",
                "Incorporate 30g+ daily dietary fiber with high viscous fraction (chia, flax, psyllium).",
                "Ensure 7-8 hours quality sleep; sleep deprivation raises cortisol and next-morning insulin resistance."
            ),
            strictlyProhibited = listOf(
                "Refined white sugar, sodas, packaged fruit juices, and sweetened bubble teas.",
                "High-fructose corn syrup (HFCS) and refined flour (maida/white bread/pastries).",
                "Deep-fried trans-fat snacks that prolong hepatic insulin insensitivity.",
                "Skipping meals followed by binge eating high-glycemic carbohydrates."
            ),
            superfoods = listOf("Sprouted fenugreek seeds", "Ceylon cinnamon", "Bitter gourd (karela)", "Apple cider vinegar before meals", "Chia seeds", "Lentils"),
            monitoringSchedule = "Fasting glucose daily upon waking; 2-hour postprandial checks 2x/week; HbA1c every 90 days.",
            linkedRecipeCategory = "Blood Sugar Friendly"
        ),

        // 2. Type 1 Diabetes & Hypoglycemia (Rule of 15)
        DisorderProtocol(
            id = "dis_t1_diabetes",
            name = "Type 1 Diabetes & Hypoglycemia Crisis",
            category = "Metabolic",
            subtitle = "Beta-Cell Insufficiency, Ketone Risks & Rapid Lows",
            emergencyThreshold = "Blood Glucose < 70 mg/dL or > 250 mg/dL with Ketones > 0.6 mmol/L",
            crisisActionPlan = listOf(
                "RULE OF 15 FOR LOWS (<70 mg/dL): Immediately consume 15g fast-acting sugar (1/2 cup fruit juice, 3 glucose tablets, or 1 tbsp honey).",
                "Sit down, rest completely, and set timer for exactly 15 minutes.",
                "Re-check blood glucose. If still under 70 mg/dL, repeat with another 15g of fast carbs.",
                "Once stabilized above 90 mg/dL, eat a protein snack (nuts or cheese) to prevent a secondary crash.",
                "IF HIGH (>250 mg/dL): Check blood/urine ketones immediately; administer prescribed correction bolus; call physician if vomiting."
            ),
            safeBiomarkerRange = "Target Time in Range (TIR 70-180 mg/dL): > 70% | Time Below 70 mg/dL: < 4%",
            clinicalDos = listOf(
                "Master accurate carbohydrate counting (insulin-to-carb ratios).",
                "Carry fast-acting glucose tablets and emergency glucagon kit at all times.",
                "Pre-bolus rapid-acting insulin 10-15 minutes prior to meal ingestion.",
                "Hydrate heavily to assist kidney clearance during elevated numbers."
            ),
            strictlyProhibited = listOf(
                "Treating low blood sugar with high-fat sweets (chocolate/pastries) which delays sugar absorption by 30-45 minutes.",
                "Engaging in high-intensity cardiovascular exercise with active ketones.",
                "Skipping blood glucose checks prior to operating motor vehicles."
            ),
            superfoods = listOf("Pure glucose tablets for lows", "Lean poultry", "Green vegetables", "Avocado", "Wild salmon"),
            monitoringSchedule = "Continuous Glucose Monitor (CGM) or fingerstick checks before every meal, bedtime, and pre-exercise.",
            linkedRecipeCategory = "Blood Sugar Friendly"
        ),

        // 3. Hypertension (High Blood Pressure)
        DisorderProtocol(
            id = "dis_hypertension",
            name = "Hypertension (High Blood Pressure)",
            category = "Cardiovascular",
            subtitle = "Arterial Stiffness, Endothelial Resistance & Hypertensive Urgency",
            emergencyThreshold = "Systolic BP > 180 mmHg or Diastolic BP > 120 mmHg (Hypertensive Crisis)",
            crisisActionPlan = listOf(
                "CRISIS (>180 / 120 mmHg): Check for chest tightness, shortness of breath, blurred vision, or numbness. Seek emergency room care immediately.",
                "ELEVATED BP (130-140 / 80-90 mmHg): Sit upright in quiet room with feet flat on floor for 5 minutes without speaking.",
                "Practice 4-7-8 Parasympathetic Vagus Breathing: Inhale through nose for 4s, hold for 7s, slow exhale through mouth for 8s (repeat 5 cycles).",
                "Drink 300ml cold water; avoid all coffee, pre-workouts, nicotine, and high-sodium snacks."
            ),
            safeBiomarkerRange = "Optimal: < 120/80 mmHg | Elevated: 120-129/<80 | Stage 1: 130-139/80-89 | Stage 2: >= 140/90 mmHg",
            clinicalDos = listOf(
                "Follow DASH Nutritional Diet: Maximize potassium (3,500 - 4,700 mg/day) and magnesium.",
                "Keep daily sodium intake strictly below 1,500mg to 2,000mg (less than 1 level tsp salt).",
                "Engage in 150 minutes of weekly moderate aerobic exercise (brisk walking, swimming).",
                "Drink 2 cups of brewed hibiscus tea daily (clinically proven to lower systolic BP by 6-7 mmHg)."
            ),
            strictlyProhibited = listOf(
                "Table salt shakers, MSG, soy sauce, and high-sodium bouillon cubes.",
                "Cured meats (bacon, salami, hot dogs) and canned soups without low-sodium labels.",
                "Commercial pickles, chips, salted nuts, and processed frozen meals.",
                "Excessive caffeine and over-the-counter NSAIDs (ibuprofen) which cause sodium retention."
            ),
            superfoods = listOf("Hibiscus calyces tea", "Beetroots (nitric oxide donor)", "Steamed spinach", "Garlic (allicin)", "Sweet potatoes", "Raw pumpkin seeds"),
            monitoringSchedule = "Morning and evening blood pressure measurements after 5 minutes of rest; weekly average tracking.",
            linkedRecipeCategory = "Heart & BP Friendly"
        ),

        // 4. Hyperlipidemia & High Cholesterol
        DisorderProtocol(
            id = "dis_cholesterol",
            name = "Hyperlipidemia & Arterial Lipids",
            category = "Cardiovascular",
            subtitle = "Elevated LDL-C, Apolipoprotein B & Triglyceride Accumulation",
            emergencyThreshold = "Triglycerides > 500 mg/dL (Acute Pancreatitis Risk) or Acute Angina",
            crisisActionPlan = listOf(
                "If Triglycerides > 500 mg/dL: Strict zero-alcohol and zero-refined-sugar restriction immediately.",
                "If experiencing chest pressure radiating to left arm or jaw, call emergency services immediately.",
                "Incorporate 10g of water-soluble beta-glucan and psyllium husk daily to accelerate fecal bile acid excretion."
            ),
            safeBiomarkerRange = "Total Cholesterol: < 200 mg/dL | LDL-C: < 100 mg/dL (High risk: < 70) | HDL-C: > 50 mg/dL | Triglycerides: < 150 mg/dL",
            clinicalDos = listOf(
                "Eat 3-5g of oat beta-glucan daily (1 bowl cooked steel-cut oats).",
                "Consume wild omega-3 rich fish (salmon, sardines, mackerel) 2-3 times per week.",
                "Switch cooking fats exclusively to extra virgin cold-pressed olive oil.",
                "Add 2 tablespoons of ground golden flaxseed and raw walnuts to daily meals."
            ),
            strictlyProhibited = listOf(
                "Hydrogenated trans-fats, margarine, commercial deep-fried baked goods.",
                "Fatty cuts of red meat, poultry skin, heavy dairy cream, and full-fat cheeses.",
                "Excessive simple sugars and alcohol, the primary drivers of hepatic VLDL and triglyceride synthesis."
            ),
            superfoods = listOf("Steel-cut oats", "Wild sardines", "Raw walnuts", "Ground flaxseed", "Avocado", "Extra virgin olive oil"),
            monitoringSchedule = "Fasting lipid profile (Total, LDL, HDL, Triglycerides) every 6 months.",
            linkedRecipeCategory = "Heart & BP Friendly"
        ),

        // 5. GERD, Acid Reflux & Gastritis
        DisorderProtocol(
            id = "dis_gerd",
            name = "GERD, Acid Reflux & Gastritis",
            category = "Gastrointestinal",
            subtitle = "Lower Esophageal Sphincter (LES) Laxity & Mucosal Irritation",
            emergencyThreshold = "Severe dysphagia (food stuck in throat), vomiting blood (coffee-ground emesis), or black tarry stools",
            crisisActionPlan = listOf(
                "ACUTE FLARE: Stand or sit completely upright. Never lie down flat during an acid reflux surge.",
                "Sip 1/2 cup warm water infused with 1/2 tsp fresh ginger juice or chew 1/2 tsp fennel seeds.",
                "Take non-calcium alginate barrier suspension if prescribed.",
                "Elevate head of bed by 6 inches (15 cm) using a wedge pillow during sleep."
            ),
            safeBiomarkerRange = "Stomach acid pH 1.5-3.5 (Normal gastric); Goal: Esophageal acid exposure time < 4%",
            clinicalDos = listOf(
                "Eat smaller, frequent meals instead of 2-3 large heavy meals.",
                "Finish all eating and drinking at least 3 hours before going to sleep.",
                "Chew food thoroughly (20-30 chews per bite) to facilitate saliva bicarbonate coating.",
                "Drink soothing ginger tea, chamomile tea, and aloe vera inner fillet juice."
            ),
            strictlyProhibited = listOf(
                "Coffee, espresso, and high-caffeine energy drinks which directly relax the LES.",
                "Citrus fruits (lemons, oranges, grapefruits) and raw tomato sauces.",
                "Peppermint and spearmint essential oils (they relax the esophageal sphincter).",
                "Spicy chili peppers, black pepper, deep-fried foods, and chocolate."
            ),
            superfoods = listOf("Fresh ginger root", "Cooked oatmeal", "Peeled sweet potatoes", "Fennel seeds", "Chamomile tea", "Steamed zucchini"),
            monitoringSchedule = "Daily symptom diary tracking meal triggers; monthly review of antacid medication dependency.",
            linkedRecipeCategory = "Gut & GERD"
        ),

        // 6. Chronic Kidney Disease (CKD Stages 1-3)
        DisorderProtocol(
            id = "dis_ckd",
            name = "Chronic Kidney Disease (CKD)",
            category = "Renal & Hepatic",
            subtitle = "eGFR Preservation, Proteinuria & Phosphorus-Potassium Balancing",
            emergencyThreshold = "eGFR rapid drop (<30 ml/min), severe hyperkalemia (>5.5 mEq/L), or bilateral peripheral edema with oliguria",
            crisisActionPlan = listOf(
                "If experiencing cardiac palpitations with known elevated potassium: emergency medical assessment immediately.",
                "Strict restriction of potassium-rich foods (bananas, potatoes, tomatoes) until laboratory clearance.",
                "Verify blood pressure is stabilized below 130/80 mmHg to reduce glomerular capillary tension."
            ),
            safeBiomarkerRange = "eGFR: > 90 ml/min (Normal) | Stage 2: 60-89 | Stage 3: 30-59 | Urine Albumin-to-Creatinine Ratio (uACR): < 30 mg/g",
            clinicalDos = listOf(
                "Moderate dietary protein (0.6 - 0.8g per kg body weight) prioritizing high-biological value egg whites and plant proteins.",
                "Leach high-potassium tubers by peeling, slicing, and soaking in warm water for 2 hours before cooking.",
                "Keep sodium below 1,500mg daily to prevent fluid overload and hypertension-driven renal decline.",
                "Drink steady, clean water as prescribed by nephrologist based on fluid retention status."
            ),
            strictlyProhibited = listOf(
                "Inorganic phosphorus food additives (found in colas, processed meats, and commercial baked mixes).",
                "Potassium chloride salt substitutes (NoSalt, Nu-Salt) which can cause lethal hyperkalemia.",
                "Over-the-counter NSAID painkillers (ibuprofen, naproxen) which constrict afferent renal arterioles."
            ),
            superfoods = listOf("Egg whites", "Cauliflower", "Apples & Cranberries", "Red bell peppers", "Cabbage", "Blueberries"),
            monitoringSchedule = "Comprehensive metabolic panel (BUN, Creatinine, eGFR, Potassium, Calcium, Phosphorus, uACR) every 3-6 months.",
            linkedRecipeCategory = "Kidney Care"
        ),

        // 7. Non-Alcoholic Fatty Liver Disease (NAFLD)
        DisorderProtocol(
            id = "dis_nafld",
            name = "Fatty Liver Disease (NAFLD / NASH)",
            category = "Renal & Hepatic",
            subtitle = "Hepatic Steatosis, Elevated ALT/AST & Insulin Resistance",
            emergencyThreshold = "Jaundice (yellowing of eyes/skin), right upper quadrant severe pain, or unexplained ascites",
            crisisActionPlan = listOf(
                "Zero alcohol consumption: complete abstinence to prevent accelerated fibrotic progression.",
                "Eliminate all beverages containing high-fructose corn syrup which undergo de novo lipogenesis in the liver.",
                "Begin daily 30-minute brisk walk to activate hepatic mitochondrial fatty acid oxidation."
            ),
            safeBiomarkerRange = "ALT: < 35 U/L (men), < 25 U/L (women) | AST: < 35 U/L | FIB-4 Index: < 1.3",
            clinicalDos = listOf(
                "Adopt an authentic Mediterranean dietary pattern rich in olive oil and cruciferous vegetables.",
                "Target a gradual 7-10% body weight reduction if BMI is elevated (reverses steatosis and liver inflammation).",
                "Consume 2-3 cups of black unsweetened coffee daily (clinically proven to reduce liver fibrosis risk).",
                "Include choline-rich foods (egg yolks, edamame, broccoli) to support hepatic VLDL export."
            ),
            strictlyProhibited = listOf(
                "Alcohol in any amount, including beer, wine, and cocktails.",
                "Sodas, sweetened iced teas, fruit juice concentrates, and processed desserts.",
                "Saturated animal fats and trans-fats that overburden hepatic lipid storage capacity."
            ),
            superfoods = listOf("Black coffee", "Extra virgin olive oil", "Broccoli & Brussels sprouts", "Artichokes", "Wild salmon", "Walnuts"),
            monitoringSchedule = "Liver enzymes (ALT, AST, GGT) and liver ultrasound/FibroScan every 6-12 months.",
            linkedRecipeCategory = "Liver Health"
        ),

        // 8. Hypothyroidism & Hashimoto's Thyroiditis
        DisorderProtocol(
            id = "dis_hypothyroid",
            name = "Hypothyroidism & Hashimoto's",
            category = "Endocrine & Hormonal",
            subtitle = "Low T3/T4 Conversion, Elevated TSH & Autoimmune Fatigue",
            emergencyThreshold = "Myxedema symptoms: extreme hypothermia (<95°F), severe confusion, or profound bradycardia (<45 bpm)",
            crisisActionPlan = listOf(
                "Take prescribed levothyroxine strictly on an empty stomach with a full glass of water.",
                "Wait at least 45-60 minutes before breakfast or coffee; wait 4 hours before iron/calcium supplements.",
                "Eat 2 organic Brazil nuts daily to deliver 100%+ daily selenium for deiodinase enzyme activity."
            ),
            safeBiomarkerRange = "TSH: 0.5 - 2.5 mIU/L (Optimal clinical range) | Free T3: 3.0 - 4.2 pg/mL | Free T4: 1.0 - 1.5 ng/dL",
            clinicalDos = listOf(
                "Ensure sufficient intake of mandatory thyroid cofactors: Selenium (Brazil nuts), Zinc (pumpkin seeds), and Iron.",
                "Cook cruciferous vegetables (broccoli, cabbage, kale) rather than consuming them raw to deactivate goitrogens.",
                "Trial a gluten-free diet if diagnosed with Hashimoto's (molecular mimicry between gliadin and thyroid tissue).",
                "Support circadian rhythm and adrenal function through morning sunlight exposure."
            ),
            strictlyProhibited = listOf(
                "Taking thyroid medication with coffee, dairy milk, soy, or calcium/iron pills.",
                "Excessive raw goitrogenic vegetables (raw kale smoothies with multiple heads of raw kale daily).",
                "Severe low-calorie starvation diets which downregulate T4 to T3 conversion."
            ),
            superfoods = listOf("Organic Brazil nuts (selenium)", "Raw pumpkin seeds (zinc)", "Cooked spinach", "Seaweed/kelp (measured iodine)", "Wild salmon"),
            monitoringSchedule = "Full thyroid panel (TSH, Free T3, Free T4, Anti-TPO, Anti-Tg antibodies) every 6-12 weeks when titrating, or every 6 months.",
            linkedRecipeCategory = "Thyroid & PCOS"
        ),

        // 9. Hyperthyroidism & Graves' Disease
        DisorderProtocol(
            id = "dis_hyperthyroid",
            name = "Hyperthyroidism & Graves' Disease",
            category = "Endocrine & Hormonal",
            subtitle = "Thyroid Hormone Excess, Tachycardia & Accelerated Metabolism",
            emergencyThreshold = "Thyroid Storm: High fever, resting heart rate > 140 bpm, agitation, or severe palpitations (Immediate ER emergency)",
            crisisActionPlan = listOf(
                "If resting pulse exceeds 120 bpm with tremors or heat intolerance, contact physician immediately.",
                "Rest in a cool, quiet, air-conditioned environment; stay well hydrated with cold water.",
                "Avoid all foods high in iodine (kelp, nori, iodized salt) which fuel thyroid hormone overproduction."
            ),
            safeBiomarkerRange = "TSH: > 0.4 mIU/L (avoid suppressed <0.01) | Free T4: < 1.8 ng/dL | Resting Heart Rate: 60-80 bpm",
            clinicalDos = listOf(
                "Eat cruciferous vegetables (cabbage, broccoli, Brussels sprouts) which naturally possess mild goitrogenic activity.",
                "Consume calcium and vitamin D dense foods to counteract rapid bone mineral turnover caused by excess thyroid hormone.",
                "Practice restorative meditation and avoid high-stimulant exercise.",
                "Use non-iodized sea salt for home cooking."
            ),
            strictlyProhibited = listOf(
                "Kelp, seaweed, nori, spirulina, and high-iodine multivitamins.",
                "Caffeine, energy drinks, and thermogenic pre-workout supplements.",
                "Cigarette smoke (massively accelerates Graves' ophthalmopathy/eye disease)."
            ),
            superfoods = listOf("Broccoli florets", "Bok choy", "Calcium-fortified plant milk", "Quinoa", "Berries"),
            monitoringSchedule = "TSH, Free T3, Free T4, and TRAb antibodies every 4-8 weeks during active therapy.",
            linkedRecipeCategory = "Thyroid & PCOS"
        ),

        // 10. Polycystic Ovary Syndrome (PCOS)
        DisorderProtocol(
            id = "dis_pcos",
            name = "Polycystic Ovary Syndrome (PCOS)",
            category = "Endocrine & Hormonal",
            subtitle = "Hyperandrogenism, Ovulatory Irregularity & Insulin Overproduction",
            emergencyThreshold = "Severe acute pelvic pain (ovarian cyst torsion risk) or heavy prolonged bleeding",
            crisisActionPlan = listOf(
                "Prioritize low-glycemic, anti-inflammatory nutrition to halt excessive ovarian androgen stimulation.",
                "Drink 2 cups of brewed spearmint tea daily to clinically lower free testosterone.",
                "Take a 15-minute post-meal walk to enhance peripheral insulin receptor sensitivity."
            ),
            safeBiomarkerRange = "LH to FSH ratio: ~1:1 | Fasting Insulin: < 8 uIU/mL | Free Testosterone: in normal female range | HOMA-IR: < 1.5",
            clinicalDos = listOf(
                "Eat adequate dietary fiber (35g+ daily) to assist hepatic clearance of excess circulating estrogen and androgens.",
                "Incorporate seed cycling: Flax/Pumpkin seeds in follicular phase; Sunflower/Sesame seeds in luteal phase.",
                "Prioritize strength and resistance training 3x/week to build glucose-clearing lean muscle mass.",
                "Supplement with Myo-Inositol & D-Chiro-Inositol (40:1 ratio) as advised by clinical dietitian."
            ),
            strictlyProhibited = listOf(
                "High-glycemic refined carbohydrates that trigger reactive insulin surges.",
                "Industrial seed oils high in inflammatory omega-6 (corn oil, soybean oil).",
                "Sugary dairy milk products containing bovine growth factors."
            ),
            superfoods = listOf("Fresh spearmint leaves", "Ground flaxseeds", "Sprouted lentils", "Avocados", "Cinnamon", "Wild salmon"),
            monitoringSchedule = "Fasting glucose + insulin (HOMA-IR), lipid panel, and total/free testosterone every 6 months.",
            linkedRecipeCategory = "Thyroid & PCOS"
        ),

        // 11. Gout & Hyperuricemia
        DisorderProtocol(
            id = "dis_gout",
            name = "Gout & Hyperuricemia",
            category = "Musculoskeletal & Autoimmune",
            subtitle = "Monosodium Urate Crystal Deposition & Podagra Flares",
            emergencyThreshold = "Acute agonizing joint pain (typically big toe or knee) with erythema, warmth, and inability to bear weight",
            crisisActionPlan = listOf(
                "ACUTE FLARE: Rest and elevate the affected joint; apply ice wrapped in cloth for 20 minutes every 2 hours.",
                "Drink 3 liters of water across the day to maximize urinary urate clearance.",
                "Drink 2 glasses of pure Montmorency tart cherry juice or eat 1 cup of tart cherries (inhibits xanthine oxidase).",
                "Take prescribed anti-inflammatory (colchicine or NSAID) immediately at first tingle."
            ),
            safeBiomarkerRange = "Serum Uric Acid: < 6.0 mg/dL (Target for crystal dissolution: < 5.0 mg/dL in severe gout)",
            clinicalDos = listOf(
                "Alkalize urinary pH using fresh lemon water, cucumbers, and celery.",
                "Maintain hydration of at least 2.5 to 3.0 liters of pure water daily.",
                "Include low-fat dairy or Greek yogurt (casein and lactalbumin promote renal uric acid excretion).",
                "Include 500mg daily vitamin C (promotes uricosuric excretion)."
            ),
            strictlyProhibited = listOf(
                "Beer and grain spirits (beer contains purines from brewer's yeast and ethanol blocks renal urate excretion).",
                "High-purine organ meats (liver, kidneys, sweetbreads) and game meats.",
                "High-purine seafood (anchovies, sardines in oil, shellfish, mussels).",
                "High-fructose corn syrup sodas (fructose phosphorylation depletes ATP into uric acid)."
            ),
            superfoods = listOf("Montmorency tart cherries", "Celery stalks and celery seed", "Cucumbers", "Lemon water", "Plain Greek yogurt", "Strawberries"),
            monitoringSchedule = "Serum uric acid test every 3-6 months; target strictly below 6.0 mg/dL.",
            linkedRecipeCategory = "Low Purine / Gout"
        ),

        // 12. Irritable Bowel Syndrome (IBS)
        DisorderProtocol(
            id = "dis_ibs",
            name = "Irritable Bowel Syndrome (IBS)",
            category = "Gastrointestinal",
            subtitle = "Visceral Hypersensitivity, Dysbiosis & Gut-Brain Axis Reactivity",
            emergencyThreshold = "Red flags: Unintentional weight loss, nocturnal diarrhea, rectal bleeding, or fever (Requires colonoscopy referral)",
            crisisActionPlan = listOf(
                "During painful cramping: Sip warm peppermint tea or enteric-coated peppermint oil capsule (relaxes smooth muscle).",
                "Adopt strict 2-week Low FODMAP elimination protocol to reset fermentable substrate load.",
                "Practice diaphragmatic gut-directed relaxation breathing for 10 minutes."
            ),
            safeBiomarkerRange = "Fecal Calprotectin: < 50 ug/g (rules out IBD) | C-Reactive Protein (CRP): < 1.0 mg/L",
            clinicalDos = listOf(
                "Identify specific trigger FODMAP groups (Fructose, Lactose, Fructans, Galacto-oligosaccharides, Polyols).",
                "Eat slowly in a relaxed, distraction-free environment.",
                "Prefer gentle soluble fiber (partially hydrolyzed guar gum / PHGG or oat bran) over abrasive insoluble wheat bran.",
                "Address gut-brain stress through mindful meditation and cognitive behavioral therapy."
            ),
            strictlyProhibited = listOf(
                "High FODMAP triggers during flares: Onions, garlic, wheat, apples, watermelon, and kidney beans.",
                "Sugar-free candies containing polyol sweeteners (sorbitol, mannitol, xylitol).",
                "Carbonated beverages, alcohol, and greasy deep-fried meals."
            ),
            superfoods = listOf("Peppermint tea", "Firm bananas", "Carrots", "Oats", "Cucumbers", "White basmati rice"),
            monitoringSchedule = "Daily food and symptom log (Bristol Stool Scale); periodic nutritional adequacy assessment.",
            linkedRecipeCategory = "Gut & GERD"
        ),

        // 13. Osteopenia & Osteoporosis
        DisorderProtocol(
            id = "dis_osteoporosis",
            name = "Osteopenia & Osteoporosis",
            category = "Musculoskeletal & Autoimmune",
            subtitle = "Bone Mineral Density Decline, T-Scores & Fracture Risk",
            emergencyThreshold = "Sudden severe back pain following minor movement or fall (Potential vertebral compression fracture)",
            crisisActionPlan = listOf(
                "Ensure home environment is free of trip hazards, loose rugs, and wet bathroom surfaces.",
                "Confirm adequate daily elemental calcium (1,000 - 1,200 mg) and Vitamin D3 (1,000 - 2,000 IU).",
                "Incorporate weight-bearing and balance exercises daily to stimulate osteoblast bone formation."
            ),
            safeBiomarkerRange = "DXA T-Score: Normal > -1.0 | Osteopenia: -1.0 to -2.5 | Osteoporosis: <= -2.5 | Serum 25(OH) Vitamin D: 40-60 ng/mL",
            clinicalDos = listOf(
                "Consume bioavailable calcium from dark leafy greens (collard greens, bok choy), fortified plant milks, and sesame seeds.",
                "Take Vitamin K2 (MK-7) alongside Vitamin D3 to guide calcium into bones and away from arterial walls.",
                "Perform progressive resistance training and brisk walking with impact.",
                "Ensure adequate high-quality dietary protein (collagen matrix comprises 30% of bone mass)."
            ),
            strictlyProhibited = listOf(
                "Excessive sodium intake (each 2,300mg sodium excreted causes ~40mg calcium loss in urine).",
                "Colas containing phosphoric acid which disrupts calcium-to-phosphorus equilibrium.",
                "Cigarette smoking and excessive alcohol consumption (>2 drinks daily)."
            ),
            superfoods = listOf("Bok choy", "Collard greens", "Toasted sesame seeds / tahini", "Wild sardines with soft bones", "Fortified almond milk"),
            monitoringSchedule = "DXA bone density scan every 2 years; annual serum 25(OH) Vitamin D check.",
            linkedRecipeCategory = "High Protein"
        ),

        // 14. Metabolic Syndrome & Insulin Resistance
        DisorderProtocol(
            id = "dis_mets",
            name = "Metabolic Syndrome (MetS)",
            category = "Metabolic",
            subtitle = "Visceral Adiposity, Dysglycemia & Systemic Endothelial Risk",
            emergencyThreshold = "Presence of 3 or more criteria: Waist >40in (men) / >35in (women), Triglycerides >150, HDL <40/50, BP >130/85, Fasting Glucose >100",
            crisisActionPlan = listOf(
                "Initiate daily 16:8 time-restricted feeding (eating window 10am - 6pm) to deplete liver glycogen and lower basal insulin.",
                "Eliminate all liquid carbohydrates and industrial seed oils.",
                "Walk 7,500 - 10,000 steps daily."
            ),
            safeBiomarkerRange = "Triglyceride/HDL Ratio: < 2.0 | Waist-to-Height Ratio: < 0.5 | Fasting Insulin: < 6 uIU/mL",
            clinicalDos = listOf(
                "Adopt a whole-food Mediterranean low-glycemic dietary framework.",
                "Focus on visceral fat loss rather than mere scale weight.",
                "Engage in combined resistance training and Zone 2 aerobic cardio.",
                "Prioritize stress management and deep sleep to keep nocturnal cortisol low."
            ),
            strictlyProhibited = listOf(
                "Sugar-sweetened beverages, ultra-processed packaged snacks, and refined grains.",
                "Sedentary prolonged sitting for more than 45 minutes without moving.",
                "Late-night snacking after 8:00 PM."
            ),
            superfoods = listOf("Extra virgin olive oil", "Avocados", "Green tea / Matcha (EGCG)", "Wild salmon", "Broccoli sprouts", "Walnuts"),
            monitoringSchedule = "Quarterly biomarker panel: Fasting glucose, HbA1c, lipid panel, waist circumference, and blood pressure.",
            linkedRecipeCategory = "Blood Sugar Friendly"
        ),

        // 15. Bronchial Asthma & Airway Inflammation
        DisorderProtocol(
            id = "dis_asthma",
            name = "Bronchial Asthma & Airway Reactivity",
            category = "Respiratory",
            subtitle = "Bronchospasm, Eosinophilic Inflammation & Environmental Triggers",
            emergencyThreshold = "Peak Expiratory Flow (PEF) < 50% of personal best, inability to speak full sentences, or chest retractions",
            crisisActionPlan = listOf(
                "EMERGENCY PROTOCOL: Sit upright; do not lie down. Take 2-4 puffs of quick-relief rescue inhaler (Albuterol) with spacer.",
                "Wait 5 minutes; if symptoms persist or PEF remains under 50%, take 2-4 additional puffs.",
                "If no improvement or severe breathlessness, dial emergency services (911 / local emergency) immediately.",
                "Avoid cold dry air; breathe through a warm scarf or mask."
            ),
            safeBiomarkerRange = "Peak Flow Meter: Green Zone (80-100% of personal best) | Inhaler Rescue Usage: < 2 times per week",
            clinicalDos = listOf(
                "Maintain anti-inflammatory Mediterranean nutrition rich in omega-3 fatty acids and Vitamin C.",
                "Check daily air quality index (AQI) and pollen forecasts before outdoor exercise.",
                "Wash bedding weekly in hot water (>130°F / 55°C) to eliminate dust mites.",
                "Warm up thoroughly for 10-15 minutes prior to cold-weather physical exertion."
            ),
            strictlyProhibited = listOf(
                "Foods containing sulfites (dried fruits, commercial wine, prepared shrimp).",
                "Exposure to active or secondhand tobacco smoke, wood-burning fireplaces, and strong synthetic fragrances.",
                "Aspirin or NSAIDs if diagnosed with Aspirin-Exacerbated Respiratory Disease (AERD)."
            ),
            superfoods = listOf("Fresh citrus fruits & berries (Vitamin C)", "Wild salmon (Omega-3)", "Turmeric ginger tea", "Apples (Quercetin)", "Spinach (Magnesium)"),
            monitoringSchedule = "Twice-daily Peak Flow Meter readings during unstable periods; review Asthma Control Test (ACT) score monthly.",
            linkedRecipeCategory = "Heart & BP Friendly"
        )
    )
}
