package org.yaml.snakeyaml.events;

import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.events.Event;

public final class CommentEvent extends Event {
    private final CommentType type;
    private final String value;

    public CommentEvent(CommentType type2, String value2, Mark startMark, Mark endMark) {
        super(startMark, endMark);
        if (type2 != null) {
            this.type = type2;
            if (value2 != null) {
                this.value = value2;
                return;
            }
            throw new NullPointerException("Value must be provided.");
        }
        throw new NullPointerException("Event Type must be provided.");
    }

    public String getValue() {
        return this.value;
    }

    public CommentType getCommentType() {
        return this.type;
    }

    /* access modifiers changed from: protected */
    public String getArguments() {
        return super.getArguments() + "type=" + this.type + ", value=" + this.value;
    }

    public Event.ID getEventId() {
        return Event.ID.Comment;
    }
}
