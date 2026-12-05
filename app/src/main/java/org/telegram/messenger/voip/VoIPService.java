package org.telegram.messenger.voip;

/**
 * Только вложенный класс: нативный код групповых звонков ищет его по имени
 * org/telegram/messenger/voip/VoIPService$RequestedParticipant и читает поля audioSsrc и userId.
 */
public final class VoIPService {
    private VoIPService() {
    }

    public static class RequestedParticipant {
        public int audioSsrc;
        public long userId;

        public RequestedParticipant(int audioSsrc, long userId) {
            this.audioSsrc = audioSsrc;
            this.userId = userId;
        }
    }
}
