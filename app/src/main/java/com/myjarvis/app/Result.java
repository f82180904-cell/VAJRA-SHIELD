package com.myjarvis.app;

/** Ek kadam ka nateeja. confirm = "haan" par chalega; slot = agla jawab isko milega. */
final class Result {
    interface Done {
        void done(Result r);
    }

    interface Job {
        void run(Done done);
    }

    interface TextJob {
        void run(String text, Done done);
    }

    final boolean ok;
    final String say;
    String show = "";      // sirf chat mein dikhane wala lamba text
    long wait = 700;       // agle kadam se pehle ruko
    Job confirm;
    TextJob slot;
    boolean secret;        // notification/screen ka text: na save ho, na AI ko jaye
    boolean chatSlot;      // halki baatcheet: naya command aaye to wahi chalao

    private Result(boolean ok, String say) {
        this.ok = ok;
        this.say = say == null ? "" : say;
    }

    static Result ok(String say) {
        return new Result(true, say);
    }

    static Result ok(String say, long wait) {
        Result r = new Result(true, say);
        r.wait = wait;
        return r;
    }

    static Result fail(String say) {
        return new Result(false, say);
    }

    static Result confirm(String question, Job job) {
        Result r = new Result(true, question);
        r.confirm = job;
        return r;
    }

    static Result ask(String question, TextJob job) {
        Result r = new Result(true, question);
        r.slot = job;
        return r;
    }

    boolean waiting() {
        return confirm != null || slot != null;
    }
}
