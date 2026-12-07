package com.manojlovski.carmarket.images;

// Looks at a new car photo or company logo for sexual or violent content before it goes on the site. See the
// README's "Photo check": OpenAI's moderation when OPENAI_API_KEY is set, otherwise nothing is checked.
public interface ImageCheck {

    // FINE: goes on the site. DOUBTFUL: goes on the site, and the admins get a report to look at it. REFUSED:
    // turned away. NOT_CHECKED: the check didn't answer; goes on the site, with a report as for DOUBTFUL.
    enum Verdict { FINE, DOUBTFUL, REFUSED, NOT_CHECKED }

    // what: the worst finding, e.g. "violence/graphic 0.62", for the admins; null when FINE
    record Result(Verdict verdict, String what) {
        public static final Result FINE = new Result(Verdict.FINE, null);
    }

    Result check(byte[] image, String contentType);
}
