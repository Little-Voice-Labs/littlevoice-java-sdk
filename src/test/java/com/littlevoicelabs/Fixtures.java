package com.littlevoicelabs;

/** JSON bodies shaped like the real server's. */
final class Fixtures {
    private Fixtures() {}

    static final String META = "\"littlevoice_version\":\"0.4.0\"";

    static final String USAGE = "{\"tier\":\"payg\",\"price_plan\":\"payg-2025\",\"rate_usd_per_minute\":0.045,"
            + "\"this_call_seconds\":2,\"this_call_cost_usd\":0.0015,\"requests_per_minute_limit\":60,"
            + "\"requests_remaining_this_minute\":59,\"minutes_used\":1.5,\"minutes_used_period\":\"calendar_month\","
            + "\"minutes_remaining\":98.5,\"next_expiry\":\"2027-06-01\"}";

    static final String USAGE_CUSTOM = "{\"tier\":\"custom\",\"price_plan\":\"custom-acme\",\"rate_usd_per_minute\":0.04333,"
            + "\"this_call_seconds\":0,\"this_call_cost_usd\":0,\"requests_per_minute_limit\":600,"
            + "\"requests_remaining_this_minute\":null,\"minutes_used\":120.25,\"minutes_used_period\":\"calendar_month\","
            + "\"minutes_remaining\":412.5,\"next_expiry\":\"2027-03-01\"}";

    static final String SCORE_GOP = "{" + META + ",\"mode\":\"gop\",\"gop_threshold\":50.0,\"mean_score\":72,"
            + "\"expected_ipa\":\"ʃ ɪ p\",\"heard_ipa\":\"s ɪ p\",\"heard_ipa_raw\":\"sɪp\",\"phone_error_rate\":0.3333,"
            + "\"counts\":{\"expected_phones\":3,\"substitutions\":1,\"deletions\":0,\"insertions\":0},"
            + "\"tolerance\":0,\"words\":[{\"word\":\"ship\",\"expected\":\"ʃ ɪ p\",\"heard\":\"s ɪ p\",\"correct\":true,"
            + "\"start\":0.12,\"end\":0.5,\"errors\":[{\"type\":\"substitution\",\"expected\":\"ʃ\",\"heard\":\"s\",\"position\":0}],"
            + "\"match_correct\":false,\"score\":72,\"sounded_like\":{\"ʃ\":\"s\"},"
            + "\"phone_scores\":[{\"phone\":\"ʃ\",\"score\":31},{\"phone\":\"ɪ\",\"score\":90},{\"phone\":\"p\",\"score\":95}],"
            + "\"brand_new_word_field\":1}],"
            + "\"alignment\":[{\"type\":\"substitution\",\"expected\":\"ʃ\",\"heard\":\"s\",\"word\":0,\"position\":0,\"start\":0.12,\"end\":0.2}],"
            + "\"duration_s\":0.8,\"inference_s\":0.1,\"processing_s\":0.2,\"notes\":[\"Scores support a teacher's judgment.\"],"
            + "\"brand_new_top_field\":{\"x\":[1,2]},\"usage\":" + USAGE + "}";

    static final String SCORE_MINIMAL = "{" + META + ",\"mode\":\"match\",\"expected_ipa\":\"ʃ ɪ p\",\"heard_ipa\":\"ʃ ɪ p\","
            + "\"heard_ipa_raw\":\"ʃɪp\",\"phone_error_rate\":0,\"counts\":{\"expected_phones\":3,\"substitutions\":0,"
            + "\"deletions\":0,\"insertions\":0},\"tolerance\":0,\"words\":[{\"word\":\"ship\",\"expected\":\"ʃ ɪ p\","
            + "\"heard\":\"ʃ ɪ p\",\"correct\":true,\"start\":null,\"end\":null}],\"duration_s\":0.8,"
            + "\"inference_s\":0.1,\"processing_s\":0.2}";

    static final String PHONEMES = "{" + META + ",\"heard_ipa\":\"ʃ ɪ p\",\"heard_ipa_raw\":\"ʃɪp\","
            + "\"symbols\":[{\"symbol\":\"ʃ\",\"start\":0.1,\"end\":0.2}],\"duration_s\":0.8,\"inference_s\":0.1,\"processing_s\":0.2}";

    static final String READ = "{"
            + "\"littlevoice_version\":\"0.4.0\",\"passage\":\"Sam has a dog.\",\"passage_words\":4,\"attempted_words\":4,\"correct_words\":3,"
            + "\"possible_misread_words\":1,\"accuracy\":0.75,\"words_correct_per_minute\":42.5,\"reading_seconds\":4.2,"
            + "\"words\":[{\"index\":0,\"word\":\"Sam\",\"result\":\"correct\",\"expected_ipa\":\"s æ m\",\"heard_ipa\":\"s æ m\",\"score\":88,\"start\":0.1,\"end\":0.4},"
            + "{\"index\":1,\"word\":\"has\",\"result\":\"possible_misread\",\"score\":30,\"word_model\":\"correct\",\"sounded_like\":{\"z\":\"s\"},\"start\":0.5,\"end\":0.8},"
            + "{\"index\":2,\"word\":\"a\",\"result\":\"substitution\",\"said\":\"the\",\"said_ipa\":\"ð ə\",\"expected_ipa\":\"ə\",\"start\":null,\"end\":null},"
            + "{\"index\":3,\"word\":\"dog\",\"result\":\"some_future_result\"}],"
            + "\"insertions\":[{\"after_index\":-1,\"said\":\"um\",\"type\":\"insertion\",\"start\":0.0,\"end\":0.1}],"
            + "\"flags\":[\"noisy_audio\"],\"notes\":[\"n\"],\"transcript\":\"um Sam has the dog\","
            + "\"chunks\":[{\"index\":0,\"start\":0,\"end\":4.2,\"forced_cut\":false,\"text\":\"um Sam has the dog\"}],"
            + "\"audio_quality\":{\"snr_db\":null,\"speech_seconds\":3.9,\"noisy\":true},\"misread_threshold\":40,"
            + "\"duration_s\":4.5,\"phonetic_s\":0.3,\"phonetic_on\":\"cpu\",\"word_service_s\":1.1,\"gpu_seconds\":null,"
            + "\"processing_s\":1.6,\"usage\":" + USAGE_CUSTOM + "}";

    static final String EXPLAIN = "{\"littlevoice_version\":\"0.5.0\","
            + "\"transcript\":\"um I put the the tens together no I mean I regrouped\","
            + "\"words\":[{\"word\":\"um\",\"start\":0.2,\"end\":0.4,\"confidence\":0.91,\"filler\":true},"
            + "{\"word\":\"I\",\"start\":0.5,\"end\":0.6,\"confidence\":0.98},"
            + "{\"word\":\"put\",\"start\":0.6,\"end\":0.8,\"confidence\":0.97},"
            + "{\"word\":\"the\",\"start\":0.8,\"end\":0.9,\"confidence\":0.95},"
            + "{\"word\":\"the\",\"start\":0.9,\"end\":1.0,\"confidence\":0.93},"
            + "{\"word\":\"tens\",\"start\":1.0,\"end\":1.4,\"confidence\":0.41,\"filler_before\":true},"
            + "{\"word\":\"together\",\"start\":2.6,\"end\":3.1,\"confidence\":0.96},"
            + "{\"word\":\"no\",\"start\":3.2,\"end\":3.3,\"confidence\":0.9},"
            + "{\"word\":\"I\",\"start\":3.3,\"end\":3.4,\"confidence\":0.94},"
            + "{\"word\":\"mean\",\"start\":3.4,\"end\":3.6,\"confidence\":0.92},"
            + "{\"word\":\"I\",\"start\":3.6,\"end\":3.7,\"confidence\":0.97},"
            + "{\"word\":\"regrouped\",\"start\":null,\"end\":null,\"confidence\":null,\"timing_estimated\":true,\"new_word_field\":1}],"
            + "\"timing\":{\"duration_s\":4.5,\"speech_s\":2.0,\"words_per_minute\":300.0,\"pause_threshold_ms\":700,"
            + "\"pauses\":[{\"start\":1.4,\"end\":2.6,\"duration_s\":1.2,\"after_word\":5,\"before_word\":6},"
            + "{\"start\":0.0,\"end\":0.2,\"duration_s\":0.2,\"after_word\":null,\"before_word\":0}],\"longest_pause_s\":1.2},"
            + "\"fillers\":{\"count\":2,\"words\":[\"um\"],\"inferred\":[{\"before_word\":5,\"at\":0.98},{\"before_word\":11,\"at\":null}],"
            + "\"approximate\":true},"
            + "\"self_corrections\":[{\"start\":0.8,\"end\":1.0,\"type\":\"repeat\",\"said\":\"the the\",\"words\":[3,4]},"
            + "{\"start\":null,\"end\":null,\"type\":\"restart\",\"said\":\"no I mean I regrouped\",\"words\":[7,11]},"
            + "{\"start\":4.0,\"end\":4.1,\"type\":\"some_future_type\",\"said\":\"x\",\"words\":[0,0]}],"
            + "\"key_terms\":[{\"term\":\"tens\",\"said\":true,\"count\":1,\"times\":[1.0]},"
            + "{\"term\":\"regroup\",\"said\":true,\"count\":1,\"times\":[null]},"
            + "{\"term\":\"because\",\"said\":false,\"count\":0,\"times\":[]}],"
            + "\"low_confidence_words\":[{\"index\":5,\"word\":\"tens\",\"start\":1.0,\"confidence\":0.41}],"
            + "\"flags\":[\"noisy_audio\",\"confidence_unavailable\"],"
            + "\"notes\":[\"Features, not scores: they support a teacher's judgment.\"],"
            + "\"chunks\":[{\"index\":0,\"start\":0,\"end\":4.5,\"forced_cut\":false,\"text\":\"um I put the the tens together no I mean I regrouped\"}],"
            + "\"audio_quality\":{\"snr_db\":null,\"speech_seconds\":3.1,\"noisy\":true},"
            + "\"duration_s\":4.5,\"phonetic_s\":0.4,\"phonetic_on\":\"gpu\",\"word_service_s\":1.2,\"gpu_seconds\":1.6,"
            + "\"processing_s\":1.9,\"prompt\":\"How did you solve 23 + 18?\",\"usage\":" + USAGE + "}";

    /** An explanation with nothing recognised: optional fields absent, nullable ones null. */
    static final String EXPLAIN_EMPTY = "{"
            + "\"littlevoice_version\":\"0.5.0\",\"transcript\":\"\",\"words\":[],"
            + "\"timing\":{\"duration_s\":1.0,\"speech_s\":null,\"words_per_minute\":null,\"pause_threshold_ms\":900,"
            + "\"pauses\":[],\"longest_pause_s\":0.0},"
            + "\"fillers\":{\"count\":0,\"words\":[],\"inferred\":[],\"approximate\":false},"
            + "\"self_corrections\":[],\"key_terms\":[],\"low_confidence_words\":[],\"flags\":[\"no_words_recognised\"],"
            + "\"chunks\":[],\"audio_quality\":{\"snr_db\":12.5,\"speech_seconds\":0.0,\"noisy\":false},"
            + "\"duration_s\":1.0,\"phonetic_s\":0.1,\"phonetic_on\":\"cpu\",\"word_service_s\":0.3,\"gpu_seconds\":null,"
            + "\"processing_s\":0.5,\"prompt\":null}";

    static final String TRANSCRIBE = "{\"littlevoice_version\":\"0.4.0\","
            + "\"text\":\"Sam has a big dog\",\"chunks\":[{\"index\":0,\"start\":0,\"end\":2,\"forced_cut\":true,\"text\":\"Sam has a big dog\"}],"
            + "\"audio_quality\":{\"snr_db\":21.5,\"speech_seconds\":1.8,\"noisy\":false},\"duration_s\":2.0,"
            + "\"word_service_s\":0.9,\"gpu_seconds\":1.2,\"processing_s\":1.0}";

    static final String G2P = "{" + META + ",\"text\":\"ship red\",\"expected_ipa\":\"ʃ ɪ p ɹ ɛ d\","
            + "\"words\":[{\"word\":\"ship\",\"ipa\":[\"ʃ ɪ p\"],\"source\":\"lexicon\"},{\"word\":\"red\",\"ipa\":[\"ɹ ɛ d\"],\"source\":\"lexicon\"}]}";

    static final String HEALTH_OK = "{\"status\":\"ok\",\"threads\":4," + META + ",\"word_service\":\"configured\"}";

    static final String HEALTH_LOADING = "{\"status\":\"loading\",\"detail\":null,\"word_service\":\"down\"," + META + "}";

    static final String PRICING = "{\"currency\":\"usd\",\"price_book_version\":2,\"free_minutes\":30,"
            + "\"free_minutes_need_card\":false,"
            + "\"billing\":{\"unit\":\"second\",\"minimum_seconds\":1,\"round_up_to_seconds\":1},"
            + "\"packs\":[{\"code\":\"starter\",\"name\":\"Starter\",\"minutes\":200,\"price_cents\":1000,"
            + "\"price_usd\":\"10.00\",\"rate_cents_per_minute\":\"5\",\"rate_usd_per_minute\":\"0.05\"},"
            + "{\"code\":\"school\",\"name\":\"School\",\"minutes\":5000,\"price_cents\":20000,"
            + "\"price_usd\":\"200.00\",\"rate_cents_per_minute\":\"4\",\"rate_usd_per_minute\":\"0.04\"}],"
            + "\"expiry\":{\"months\":12,\"applies_to_free_minutes\":true}}";

    static final String OFFERS = "{\"offers\":[{\"id\":\"6f1c2a9e-1b2c-4d3e-8f90-123456789abc\",\"name\":\"District 50k\","
            + "\"minutes\":50000,\"rate_usd_per_minute\":\"0.035\",\"price_usd\":\"1750.00\",\"last_buy_on\":\"2027-01-31\"},"
            + "{\"id\":\"0a0b0c0d-0000-4000-8000-000000000001\",\"name\":\"Pilot\",\"minutes\":1000,"
            + "\"rate_usd_per_minute\":\"0.04\",\"price_usd\":\"40.00\",\"last_buy_on\":null}],\"usage\":" + USAGE + "}";

    static final String PURCHASES = "{\"purchases\":[{\"checkout_id\":\"9d8c7b6a-0000-4000-8000-00000000000a\","
            + "\"pack_code\":null,\"offer_id\":\"6f1c2a9e-1b2c-4d3e-8f90-123456789abc\",\"name\":\"District 50k\","
            + "\"minutes\":50000,\"price_usd\":\"1750.00\",\"status\":\"payment_pending\","
            + "\"created_at\":\"2026-12-20T10:15:00+00:00\",\"paid_at\":null},"
            + "{\"checkout_id\":\"9d8c7b6a-0000-4000-8000-00000000000b\",\"pack_code\":\"starter\",\"offer_id\":null,"
            + "\"name\":\"Starter\",\"minutes\":200,\"price_usd\":\"10.00\",\"status\":\"paid\","
            + "\"created_at\":\"2026-12-01T09:00:00+00:00\",\"paid_at\":\"2026-12-01T09:02:30+00:00\"}],"
            + "\"usage\":" + USAGE + "}";

    static final String CHECKOUT = "{\"checkout_id\":\"9d8c7b6a-0000-4000-8000-00000000000c\","
            + "\"checkout_url\":\"https://checkout.stripe.com/c/pay/cs_test_abc\","
            + "\"purchase\":{\"pack_code\":\"starter\",\"offer_id\":null,\"name\":\"Starter\",\"minutes\":200,"
            + "\"price_usd\":\"10.00\",\"price_book_version\":2},\"usage\":" + USAGE + "}";

    static String error(String code, String message, String extra) {
        return "{\"error\":{\"code\":\"" + code + "\",\"message\":\"" + message + "\"" + (extra == null ? "" : "," + extra)
                + "}," + META + "}";
    }
}
