package com.example.game.model

import java.util.Locale

object Localization {

    data class TrialText(
        val title: String,
        val subtitle: String,
        val introVerse: String,
        val outroVerse: String,
        val objective: String
    )

    fun gameTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "HAFT KHAN: ROSTAM"
        AppLanguage.FA -> "هفت خان رستم"
    }

    fun gameSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "7 Seasons • 49 Trials of the Shahnameh"
        AppLanguage.FA -> "۷ فصل • ۴۹ مرحله از شاهنامه فردوسی"
    }

    fun text(key: String, lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> enMap[key] ?: key
        AppLanguage.FA -> faMap[key] ?: enMap[key] ?: key
    }

    fun format(key: String, lang: AppLanguage, vararg args: Any): String {
        val formatted = String.format(Locale.US, text(key, lang), *args)
        return localizeDigits(formatted, lang)
    }

    fun localizeDigits(input: String, lang: AppLanguage): String {
        if (lang != AppLanguage.FA) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(('۰'.code + (ch - '0')).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun presetLabel(preset: GraphicsPreset, lang: AppLanguage): String = when (preset) {
        GraphicsPreset.AUTO -> text("preset_auto", lang)
        GraphicsPreset.LOW -> text("preset_low", lang)
        GraphicsPreset.MEDIUM -> text("preset_medium", lang)
        GraphicsPreset.HIGH -> text("preset_high", lang)
        GraphicsPreset.ULTRA -> text("preset_ultra", lang)
    }

    fun trialText(trial: TrialId, lang: AppLanguage): TrialText = when (lang) {
        AppLanguage.EN -> enTrials[trial]!!
        AppLanguage.FA -> faTrials[trial]!!
    }

    fun stageTitle(stage: StageId, lang: AppLanguage): String {
        val level = stage.safeLevel
        if (level == TrialId.LEVELS_PER_SEASON) {
            return when (lang) {
                AppLanguage.EN -> "Level 7: ${text("boss_finale", lang)} — ${trialText(stage.season, lang).title.substringAfter(": ")}"
                AppLanguage.FA -> "مرحله ۷: ${text("boss_finale", lang)} — ${trialText(stage.season, lang).title.substringAfter(": ")}"
            }
        }
        val nameKey = "s${stage.season.index}_l${level}_name"
        val fallbackKey = "level_${level}_name"
        val stageName = when (lang) {
            AppLanguage.EN -> enMap[nameKey] ?: enMap[fallbackKey] ?: "Stage $level"
            AppLanguage.FA -> faMap[nameKey] ?: faMap[fallbackKey] ?: "مرحله $level"
        }
        return format("level_title_fmt", lang, level, stageName)
    }

    fun stageObjective(stage: StageId, lang: AppLanguage): String {
        if (stage.isBossLevel || stage.season == TrialId.KHAN_2_DESERT) {
            return trialText(stage.season, lang).objective
        }
        return if (stage.safeLevel >= 5) {
            text("obj_clear_elite", lang)
        } else {
            text("obj_clear_stage", lang)
        }
    }

    fun enKeys(): Set<String> = enMap.keys
    fun faKeys(): Set<String> = faMap.keys

    private val enTrials = mapOf(
        TrialId.KHAN_1_LION to TrialText(
            title = "Khan I: The Fierce Lion",
            subtitle = "Moonlit Reed Field",
            introVerse = "While Rostam slumbered among the tall reeds beneath a silver moon, a prowling lion burst from the thicket—only faithful Rakhsh stood guard.",
            outroVerse = "Rakhsh struck with hooves of iron and Rostam's blade fell true. Together, hero and steed crossed the first threshold toward Mazandaran.",
            objective = "Defeat the Lion alongside Rakhsh"
        ),
        TrialId.KHAN_2_DESERT to TrialText(
            title = "Khan II: Desert of Thirst",
            subtitle = "Sun-Scorched Wastes",
            introVerse = "No water lay across the burning sands. Parched and faint, Rostam knelt in prayer—and a wild ram appeared to guide him through the mirage.",
            outroVerse = "At the hidden turquoise spring, Rostam drank deeply and bathed Rakhsh. Strength returned to his limbs for the terrors ahead.",
            objective = "Follow the Guiding Ram to the Hidden Spring"
        ),
        TrialId.KHAN_3_DRAGON to TrialText(
            title = "Khan III: The Fire Dragon",
            subtitle = "Canyon of Embers",
            introVerse = "A monstrous dragon coiled through the mountain pass, breathing crimson flame across the stone.",
            outroVerse = "With arrow and shamshir, Rostam pierced the beast's scales. The Babr-e Bayan armor now shines with renewed legend.",
            objective = "Slay the Dragon (Use Bow when airborne, Gorz/Sword on ground)"
        ),
        TrialId.KHAN_4_SORCERESS to TrialText(
            title = "Khan IV: The Sorceress",
            subtitle = "Enchanted Oasis",
            introVerse = "An oasis of wine and song veiled a deadly trap. When Rostam spoke the Creator's name, the sorceress's dark illusion shattered.",
            outroVerse = "All three illusion crystals broken, the witch fell in her true monstrous form. The road to Mazandaran lies open.",
            objective = "Shatter the 3 Illusion Crystals, then defeat Jadu"
        ),
        TrialId.KHAN_5_OLAD to TrialText(
            title = "Khan V: Champion Olad",
            subtitle = "Highland Watch",
            introVerse = "Olad, lord of the borderland march, barred the mountain trail with steel and pride.",
            outroVerse = "Spared upon defeat, Olad swore fealty and guided Rostam toward the shadowed caves of the Divs.",
            objective = "Defeat and capture Champion Olad"
        ),
        TrialId.KHAN_6_ARZHANG to TrialText(
            title = "Khan VI: Arzhang Div",
            subtitle = "Cursed Forest & Cavern Gate",
            introVerse = "At the gates of Mazandaran's camp, the demon warlord Arzhang rallied his horned vanguard.",
            outroVerse = "Arzhang Div's banner lies broken in the dust. Ahead yawns the black cavern of Div-e Sepid.",
            objective = "Defeat the Demon Guards & Warlord Arzhang Div"
        ),
        TrialId.KHAN_7_DIV_SEPID to TrialText(
            title = "Khan VII: Div-e Sepid",
            subtitle = "The Black Cavern",
            introVerse = "Deep inside the lightless mountain loomed the White Demon, captor of King Kay Kavus's sight.",
            outroVerse = "With the White Demon slain and its blood anointing the king's eyes, Kay Kavus saw once more—and Rostam claimed the White Div's horned helm.",
            objective = "Vanquish Div-e Sepid across all 3 phases"
        )
    )

    private val faTrials = mapOf(
        TrialId.KHAN_1_LION to TrialText(
            title = "خان اول: نبرد با شیر",
            subtitle = "نیزار مهتابی",
            introVerse = "هنگامی که رستم در نیزار زیر نور ماه به خواب رفت، شیری درنده حمله آورد و رخشِ وفادار به دفاع برخاست.",
            outroVerse = "رخش با سم‌های پولادین و رستم با شمشیر، شیر را از پای درآوردند و نخستین خان را پشت سر گذاشتند.",
            objective = "همراه با رخش شیر را شکست دهید"
        ),
        TrialId.KHAN_2_DESERT to TrialText(
            title = "خان دوم: بیابان و تشنگی",
            subtitle = "شنزار سوزان",
            introVerse = "در صحرای سوزان آبی نبود؛ رستم به درگاه یزدان نیایش کرد و میشی راهنما در سراب پدیدار شد.",
            outroVerse = "در چشمه فیروزه‌ای پنهان، رستم و رخش سیراب شدند و توان خود را بازیافتند.",
            objective = "میش راهنما را تا چشمه پنهان دنبال کنید"
        ),
        TrialId.KHAN_3_DRAGON to TrialText(
            title = "خان سوم: اژدها",
            subtitle = "تنگه خاکستر",
            introVerse = "اژدهایی سهمگین با نفس آتشین راه کوهستان را بسته بود.",
            outroVerse = "رستم با تیر و شمشیر اژدها را کشت و زره‌اش، ببر بیان، درخششی تازه یافت.",
            objective = "اژدها را شکست دهید (در پرواز با کمان، روی زمین با گرز و شمشیر)"
        ),
        TrialId.KHAN_4_SORCERESS to TrialText(
            title = "خان چهارم: زن جادو",
            subtitle = "واحه جادویی",
            introVerse = "باغی پرنغمه دامی فریبنده بود؛ با نام یزدان جادوی جادوگر در هم شکست.",
            outroVerse = "با شکستن سه بلور جادو، جادوگر در چهره واقعی‌اش مغلوب شد.",
            objective = "۳ بلور فریب را بشکنید و جادوگر را شکست دهید"
        ),
        TrialId.KHAN_5_OLAD to TrialText(
            title = "خان پنجم: اولاد",
            subtitle = "گذرگاه کوهستان",
            introVerse = "اولاد، مرزدار دلیر مازندران، راه بر تهمتن بست.",
            outroVerse = "رستم اولاد را به بند کشید تا راهنمای او به غار دیوان باشد.",
            objective = "اولاد را شکست دهید و اسیر کنید"
        ),
        TrialId.KHAN_6_ARZHANG to TrialText(
            title = "خان ششم: ارژنگ دیو",
            subtitle = "جنگل نفرین‌شده",
            introVerse = "در برابر لشکرگاه دیوان، ارژنگ دیو با سپاه شاخدار خود صف آراست.",
            outroVerse = "ارژنگ دیو به خاک افتاد و اکنون دروازه غار سیاه دیو سپید پیش روست.",
            objective = "دیوان نگهبان و ارژنگ دیو را شکست دهید"
        ),
        TrialId.KHAN_7_DIV_SEPID to TrialText(
            title = "خان هفتم: دیو سپید",
            subtitle = "غار سیاه",
            introVerse = "در ژرفای غار تاریک، دیو سپید غول‌پیکر در کمین نشسته بود.",
            outroVerse = "با کشته شدن دیو سپید، خون او بینایی کیکاووس شاه را بازگرداند و رستم کلاه‌خود دیو سپید را بر سر نهاد.",
            objective = "دیو سپید را در سه مرحله نابود کنید"
        )
    )

    private val enMap = mapOf(
        "play_campaign" to "BEGIN SEVEN TRIALS",
        "continue_trial" to "CONTINUE KHAN",
        "trial_select" to "SEVEN TRIALS",
        "skill_armory" to "SKILLS & ARMORY",
        "settings" to "SETTINGS",
        "back" to "BACK",
        "resume" to "RESUME",
        "restart_trial" to "RESTART TRIAL",
        "main_menu" to "MAIN MENU",
        "next_trial" to "NEXT TRIAL",
        "begin_battle" to "ENTER TRIAL",
        "skip" to "SKIP",
        "paused" to "PAUSED",
        "victory_title" to "KING KAY KAVUS RESTORED",
        "victory_desc" to "All Seven Trials are complete. Rostam's legend echoes across Iran, and the White Div's helmet rests upon his brow.",
        "defeat_title" to "FALLEN IN MAZANDARAN",
        "defeat_desc" to "Even the mightiest hero may rise again. Rekindle your spirit and face the trial anew.",
        "retry" to "RISE AGAIN",
        "hp" to "HEALTH",
        "stamina" to "STAMINA",
        "rakhsh" to "RAKHSH",
        "thirst" to "HYDRATION",
        "heat" to "HEAT",
        "arrows" to "ARROWS",
        "weapon_gorz" to "GORZ",
        "weapon_sword" to "SHAMSHIR",
        "weapon_bow" to "BOW",
        "arrow_iron" to "IRON",
        "arrow_fire" to "FIRE",
        "arrow_piercing" to "PIERCE",
        "cam_3p" to "3P",
        "cam_1p" to "1P",
        "mount" to "MOUNT",
        "dismount" to "DISMOUNT",
        "attack" to "ATK",
        "heavy" to "HVY",
        "dodge" to "DODGE",
        "block" to "GUARD",
        "jump" to "JUMP",
        "aim" to "AIM",
        "fire" to "FIRE",
        "skills_header" to "HEROIC SKILL TREE",
        "skill_points" to "SKILL POINTS",
        "xp_label" to "HERO XP",
        "branch_strength" to "STRENGTH (Mace & Sword)",
        "branch_strength_desc" to "+18% melee & stagger damage per rank",
        "branch_archery" to "ARCHERY (Persian Bow)",
        "branch_archery_desc" to "+20% bow damage & faster draw per rank",
        "branch_endurance" to "ENDURANCE (Vitality)",
        "branch_endurance_desc" to "+25 HP, +18 Stamina, +3% armor per rank",
        "upgrade" to "UPGRADE",
        "armory_header" to "ARMOR OF LEGENDS",
        "armor_chainmail" to "Persian Scale Mail",
        "armor_babr" to "Babr-e Bayan (Tiger-Hide)",
        "armor_div" to "Div-e Sepid Helm & Babr",
        "equipped" to "EQUIPPED",
        "equip" to "EQUIP",
        "locked_trial" to "Complete Khan %d to unlock",
        "graphics_quality" to "Graphics Preset",
        "motion_blur" to "Subtle Motion Blur",
        "music_vol" to "Persian Music Volume",
        "sfx_vol" to "Combat SFX Volume",
        "voice_narration" to "Voice Narration",
        "subtitles" to "Subtitles",
        "cam_sens" to "Camera Sensitivity",
        "language" to "Language",
        "customize_hud" to "Customize Touch Controls",
        "reset_hud" to "Reset Default Layout",
        "save_layout" to "Save Layout",
        "hud_drag_hint" to "Drag any control button to reposition it. Use slider to resize.",
        "btn_scale" to "Button Scale",
        "locked" to "LOCKED",
        "completed" to "CONQUERED",
        "boss_lion" to "FIERCE LION OF MAZANDARAN",
        "boss_dragon" to "EMBER-BREATH DRAGON",
        "boss_jadu" to "JADU THE SORCERESS",
        "boss_olad" to "CHAMPION OLAD",
        "boss_arzhang" to "ARZHANG DIV",
        "boss_div_sepid" to "DIV-E SEPID (WHITE DEMON)",
        "toast_rakhsh_kick" to "Rakhsh strikes the Lion!",
        "toast_crystal_broken" to "Illusion Crystal Shattered!",
        "toast_jadu_revealed" to "Jadu's true form is revealed!",
        "toast_spring_found" to "Hidden Spring Reached — Hydrated!",
        "toast_phase_2" to "Phase II: Demon Minions Summoned!",
        "toast_phase_3" to "Phase III: Div-e Sepid Enraged!",
        "toast_babr_unlocked" to "Unlocked: Babr-e Bayan Tiger Armor!",
        "armor_bonus_fmt" to "+%d%% Armor",
        "level_fmt" to "%s (Lv %d/5)",
        "fps_fmt" to "%d FPS",
        "meters_fmt" to "%dm",
        "phase_fmt" to " (P%d)",
        "joy_short" to "JOY",
        "preset_auto" to "AUTO",
        "preset_low" to "LOW",
        "preset_medium" to "MEDIUM",
        "preset_high" to "HIGH",
        "preset_ultra" to "ULTRA",
        "quality_summary_fmt" to "%s (%s • %d FPS)",
        "pickup_shamshir" to "GET SHAMSHIR",
        "pickup_gorz" to "GET GORZ",
        "pickup_bow" to "GET BOW",
        "pickup_fire_arrows" to "GET FIRE ARROWS",
        "pickup_pierce_arrows" to "GET PIERCE ARROWS",
        "toast_got_shamshir" to "Equipped Shamshir!",
        "toast_got_gorz" to "Equipped Ox-Headed Gorz!",
        "toast_got_bow" to "Equipped Persian Bow (+16 Arrows)!",
        "toast_got_fire_arrows" to "Equipped Fire Arrows (+14)!",
        "toast_got_pierce_arrows" to "Equipped Piercing Arrows (+14)!",
        "pickup_health_elixir" to "DRINK ELIXIR",
        "toast_got_elixir" to "Health & Stamina Restored!",
        "seasons_title" to "SEASONS & LEVELS",
        "season_fmt" to "Season %d",
        "season_short_fmt" to "S%d • L%d",
        "season_progress_fmt" to "%d/7 Cleared",
        "stages_progress_fmt" to "%d/49 Levels",
        "continue_stage_fmt" to "CONTINUE S%d • L%d",
        "level_title_fmt" to "Level %d: %s",
        "level_badge_fmt" to "L%d",
        "xp_reward_fmt" to "+%d XP",
        "boss_finale" to "Boss Finale",
        "next_level" to "NEXT LEVEL",
        "next_season" to "NEXT SEASON",
        "obj_clear_stage" to "Defeat all vanguard enemies",
        "obj_clear_elite" to "Eliminate the elite sanctum guards",
        "toast_stage_clear" to "Level Conquered!",
        "toast_season_clear" to "Season Complete! Next Khan Unlocked!",
        "season_locked_hint" to "Complete the previous Season to unlock",
        "level_1_name" to "Outer Approach",
        "level_2_name" to "Scout Ambush",
        "level_3_name" to "Warpath",
        "level_4_name" to "Stronghold",
        "level_5_name" to "Inner Gate",
        "level_6_name" to "Sanctum Guard",
        "s1_l1_name" to "Moonlit Edge",
        "s1_l2_name" to "Reed Ambush",
        "s1_l3_name" to "Hunter's Trail",
        "s1_l4_name" to "Campfire Watch",
        "s1_l5_name" to "Stalker's Crossing",
        "s1_l6_name" to "Lion's Lair Gate",
        "s2_l1_name" to "Scorched Border",
        "s2_l2_name" to "Dry Gulch",
        "s2_l3_name" to "Mirage Ridge",
        "s2_l4_name" to "Sunlit Ruins",
        "s2_l5_name" to "Sandstorm Pass",
        "s2_l6_name" to "Hidden Trail",
        "s3_l1_name" to "Ash Foothills",
        "s3_l2_name" to "Ember Gorge",
        "s3_l3_name" to "Scorched Pillars",
        "s3_l4_name" to "Drake Cult Camp",
        "s3_l5_name" to "Obsidian Bridge",
        "s3_l6_name" to "Wyrm's Threshold",
        "s4_l1_name" to "Singing Palms",
        "s4_l2_name" to "Veiled Garden",
        "s4_l3_name" to "Mirage Court",
        "s4_l4_name" to "Shattered Pools",
        "s4_l5_name" to "Phantom Hall",
        "s4_l6_name" to "Witch's Sanctum",
        "s5_l1_name" to "Border Watch",
        "s5_l2_name" to "Iron Outpost",
        "s5_l3_name" to "Banner Road",
        "s5_l4_name" to "Olad's Garrison",
        "s5_l5_name" to "Highland Arch",
        "s5_l6_name" to "Champion's Yard",
        "s6_l1_name" to "Gloom Woods",
        "s6_l2_name" to "Horned Patrol",
        "s6_l3_name" to "Cursed Altar",
        "s6_l4_name" to "Demon Camp",
        "s6_l5_name" to "Warlord's Gate",
        "s6_l6_name" to "Iron Vanguard",
        "s7_l1_name" to "Mouth of Darkness",
        "s7_l2_name" to "Stalagmite Hall",
        "s7_l3_name" to "Echoing Chasm",
        "s7_l4_name" to "Brazier Corridor",
        "s7_l5_name" to "White Shadow",
        "s7_l6_name" to "Throne Antechamber"
    )

    private val faMap = mapOf(
        "play_campaign" to "آغاز هفت خان",
        "continue_trial" to "ادامه خان",
        "trial_select" to "انتخاب خان",
        "skill_armory" to "مهارت‌ها و زره",
        "settings" to "تنظیمات",
        "back" to "بازگشت",
        "resume" to "ادامه",
        "restart_trial" to "شروع مجدد خان",
        "main_menu" to "منوی اصلی",
        "next_trial" to "خان بعدی",
        "begin_battle" to "ورود به نبرد",
        "skip" to "رد کردن",
        "paused" to "توقف",
        "victory_title" to "کیکاووس شاه بینایی یافت",
        "victory_desc" to "هفت خان به پایان رسید. نام رستم در شاهنامه جاودان شد و کلاه‌خود دیو سپید بر سر اوست.",
        "defeat_title" to "شکست در مازندران",
        "defeat_desc" to "پهلوانان دوباره برمی‌خیزند. نیرویت را بازیاب و نبرد را از نو آغاز کن.",
        "retry" to "تلاش دوباره",
        "hp" to "سلامتی",
        "stamina" to "نیرو",
        "rakhsh" to "رخش",
        "thirst" to "آب",
        "heat" to "گرما",
        "arrows" to "تیرها",
        "weapon_gorz" to "گرز",
        "weapon_sword" to "شمشیر",
        "weapon_bow" to "کمان",
        "arrow_iron" to "آهنی",
        "arrow_fire" to "آتشین",
        "arrow_piercing" to "زره‌شکاف",
        "cam_3p" to "سوم",
        "cam_1p" to "اول",
        "mount" to "سوار",
        "dismount" to "پیاده",
        "attack" to "ضربه",
        "heavy" to "سنگین",
        "dodge" to "جاخالی",
        "block" to "دفاع",
        "jump" to "پرش",
        "aim" to "نشانه",
        "fire" to "شلیک",
        "skills_header" to "درخت مهارت پهلوانی",
        "skill_points" to "امتیاز مهارت",
        "xp_label" to "تجربه",
        "branch_strength" to "قدرت (گرز و شمشیر)",
        "branch_strength_desc" to "۱۸٪ آسیب و گیجی بیشتر در هر سطح",
        "branch_archery" to "تیراندازی (کمان کیانی)",
        "branch_archery_desc" to "۲۰٪ آسیب بیشتر کمان در هر سطح",
        "branch_endurance" to "پایداری (جان و نفس)",
        "branch_endurance_desc" to "۲۵ جان و ۱۸ نیروی بیشتر در هر سطح",
        "upgrade" to "ارتقا",
        "armory_header" to "زره پهلوانان",
        "armor_chainmail" to "زره پولادین",
        "armor_babr" to "ببر بیان",
        "armor_div" to "کلاه‌خود دیو سپید",
        "equipped" to "پوشیده",
        "equip" to "پوشیدن",
        "locked_trial" to "خان %d را تمام کنید",
        "graphics_quality" to "کیفیت گرافیک",
        "motion_blur" to "تاری حرکت ملایم",
        "music_vol" to "صدای موسیقی سنتی",
        "sfx_vol" to "صدای نبرد",
        "voice_narration" to "روایت صوتی",
        "subtitles" to "زیرنویس",
        "cam_sens" to "حساسیت دوربین",
        "language" to "زبان",
        "customize_hud" to "شخصی‌سازی دکمه‌های لمسی",
        "reset_hud" to "بازنشانی چیدمان",
        "save_layout" to "ذخیره چیدمان",
        "hud_drag_hint" to "دکمه‌ها را بکشید تا جایشان تغییر کند.",
        "btn_scale" to "اندازه دکمه‌ها",
        "locked" to "قفل",
        "completed" to "پیروز",
        "boss_lion" to "شیر درنده مازندران",
        "boss_dragon" to "اژدهای آتش‌دم",
        "boss_jadu" to "جادوگر مازندران",
        "boss_olad" to "اولاد پهلوان",
        "boss_arzhang" to "ارژنگ دیو",
        "boss_div_sepid" to "دیو سپید",
        "toast_rakhsh_kick" to "ضربه سم رخش به شیر!",
        "toast_crystal_broken" to "بلور فریب در هم شکست!",
        "toast_jadu_revealed" to "چهره واقعی جادوگر آشکار شد!",
        "toast_spring_found" to "چشمه پنهان یافت شد!",
        "toast_phase_2" to "مرحله دوم: احضار دیوان!",
        "toast_phase_3" to "مرحله سوم: خشم دیو سپید!",
        "toast_babr_unlocked" to "زره ببر بیان آزاد شد!",
        "armor_bonus_fmt" to "+%d٪ زره",
        "level_fmt" to "%s (سطح %d/۵)",
        "fps_fmt" to "%d فریم",
        "meters_fmt" to "%d متر",
        "phase_fmt" to " (مرحله %d)",
        "joy_short" to "حرکت",
        "preset_auto" to "خودکار",
        "preset_low" to "کم",
        "preset_medium" to "متوسط",
        "preset_high" to "بالا",
        "preset_ultra" to "فوق‌العاده",
        "quality_summary_fmt" to "%s (%s • %d فریم)",
        "pickup_shamshir" to "برداشتن شمشیر",
        "pickup_gorz" to "برداشتن گرز",
        "pickup_bow" to "برداشتن کمان",
        "pickup_fire_arrows" to "برداشتن تیر آتشین",
        "pickup_pierce_arrows" to "برداشتن تیر زره‌شکاف",
        "toast_got_shamshir" to "شمشیر برداشته شد!",
        "toast_got_gorz" to "گرز گاوسر برداشته شد!",
        "toast_got_bow" to "کمان کیانی برداشته شد (+۱۶ تیر)!",
        "toast_got_fire_arrows" to "تیر آتشین برداشته شد (+۱۴)!",
        "toast_got_pierce_arrows" to "تیر زره‌شکاف برداشته شد (+۱۴)!",
        "pickup_health_elixir" to "نوشیدن اکسیر",
        "toast_got_elixir" to "جان و نیرو بازیابی شد!",
        "seasons_title" to "فصل‌ها و مراحل",
        "season_fmt" to "فصل %d",
        "season_short_fmt" to "ف%d • م%d",
        "season_progress_fmt" to "%d/۷ پیروز",
        "stages_progress_fmt" to "%d/۴۹ مرحله",
        "continue_stage_fmt" to "ادامه ف%d • م%d",
        "level_title_fmt" to "مرحله %d: %s",
        "level_badge_fmt" to "م%d",
        "xp_reward_fmt" to "+%d تجربه",
        "boss_finale" to "نبرد پایانی",
        "next_level" to "مرحله بعدی",
        "next_season" to "فصل بعدی",
        "obj_clear_stage" to "تمامی پیشقراولان دشمن را شکست دهید",
        "obj_clear_elite" to "نگهبانان زبده پیش‌رو را از بین ببرید",
        "toast_stage_clear" to "مرحله فتح شد!",
        "toast_season_clear" to "فصل کامل شد! خان بعدی آزاد شد!",
        "season_locked_hint" to "برای باز شدن، فصل قبلی را کامل کنید",
        "level_1_name" to "ورودی بیرونی",
        "level_2_name" to "کمین دیده‌بانان",
        "level_3_name" to "مسیر نبرد",
        "level_4_name" to "دژ دشمن",
        "level_5_name" to "دروازه درونی",
        "level_6_name" to "نگهبانان حرم",
        "s1_l1_name" to "کرانه مهتابی",
        "s1_l2_name" to "کمین نیزار",
        "s1_l3_name" to "رد پای شکارچی",
        "s1_l4_name" to "دیده‌بانی آتش",
        "s1_l5_name" to "گذرگاه درنده",
        "s1_l6_name" to "دروازه بیشه شیر",
        "s2_l1_name" to "مرز شنزار",
        "s2_l2_name" to "دره خشک",
        "s2_l3_name" to "پشته سراب",
        "s2_l4_name" to "ویرانه‌های آفتابی",
        "s2_l5_name" to "گذرگاه توفان شن",
        "s2_l6_name" to "راه پنهان چشمه",
        "s3_l1_name" to "دامنه خاکستر",
        "s3_l2_name" to "تنگه اخگر",
        "s3_l3_name" to "ستون‌های سوخته",
        "s3_l4_name" to "لشکرگاه آتش‌پرستان",
        "s3_l5_name" to "پل سنگ سیاه",
        "s3_l6_name" to "آستانه اژدها",
        "s4_l1_name" to "نخلستان پرآوا",
        "s4_l2_name" to "باغ فریب",
        "s4_l3_name" to "تالار سراب",
        "s4_l4_name" to "حوض‌های شکسته",
        "s4_l5_name" to "دهلیز ارواح",
        "s4_l6_name" to "حرم جادوگر",
        "s5_l1_name" to "دیده‌بان مرز",
        "s5_l2_name" to "پاسگاه آهنین",
        "s5_l3_name" to "جاده پرچم‌ها",
        "s5_l4_name" to "پادگان اولاد",
        "s5_l5_name" to "طاق کوهستان",
        "s5_l6_name" to "میدان پهلوان",
        "s6_l1_name" to "جنگل تاریک",
        "s6_l2_name" to "گشت شاخداران",
        "s6_l3_name" to "آتشکده نفرین‌شده",
        "s6_l4_name" to "اردوگاه دیوان",
        "s6_l5_name" to "دروازه سردار دیو",
        "s6_l6_name" to "پیشقراولان آهنین",
        "s7_l1_name" to "دهانه تاریکی",
        "s7_l2_name" to "تالار سنگ‌تیغ",
        "s7_l3_name" to "ژرفای پژواک",
        "s7_l4_name" to "راهروی آتشدان",
        "s7_l5_name" to "سایه سپید",
        "s7_l6_name" to "پیش‌تالار تخت"
    )
}
