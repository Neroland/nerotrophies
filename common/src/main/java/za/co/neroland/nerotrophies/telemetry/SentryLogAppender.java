package za.co.neroland.nerotrophies.telemetry;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import za.co.neroland.nerolandcore.telemetry.RegistrationKnockOn;

/**
 * Log4j2 appender that feeds {@link NeroTrophiesTelemetry}. Minecraft routes essentially every
 * failure through log4j — handled errors, event-bus listener exceptions, and the crash report
 * itself — so listening on the root logger catches NeroTrophies failures without mixins. Filtering
 * (NeroTrophies-only), de-dup, rate-limiting and PII scrubbing all happen in
 * {@link NeroTrophiesTelemetry}; this only selects candidate log events.
 */
final class SentryLogAppender extends AbstractAppender {

    SentryLogAppender() {
        super("NeroTrophiesSentry", null, null, true, Property.EMPTY_ARRAY);
    }

    /**
     * Never throws: this appender sits on the root logger, so an exception here would turn another mod's
     * ordinary error log into a game crash.
     */
    @Override
    public void append(LogEvent event) {
        try {
            appendGuarded(event);
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            // Telemetry is best effort; drop this event.
        }
    }

    private static void appendGuarded(LogEvent event) {
        if (!NeroTrophiesTelemetry.isActive()) {
            return;
        }
        Level level = event.getLevel();
        if (!level.isMoreSpecificThan(Level.ERROR)) {
            return;
        }
        Throwable thrown = event.getThrown();
        if (thrown != null) {
            // Before any filter: a failed registration of another mod explains the errors that follow it.
            RegistrationKnockOn.observe(thrown);
            if (NeroTrophiesTelemetry.touchesNeroTrophies(thrown)) {
                NeroTrophiesTelemetry.capture(thrown);
            }
        } else if (level == Level.FATAL) {
            String message = event.getMessage() == null ? null : event.getMessage().getFormattedMessage();
            if (message != null && message.contains("za.co.neroland.nerotrophies")) {
                NeroTrophiesTelemetry.captureMessage(message);
            }
        }
    }
}
