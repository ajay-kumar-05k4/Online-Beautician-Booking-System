package com.glowbook.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.glowbook.common.exception.ApiException;
import com.glowbook.user.UserAccount;
import com.glowbook.user.UserAccountRepository;
import com.glowbook.user.UserStatus;

class NotificationOutboxServiceTests {
	@Test
	void enqueuePersistsDeduplicatedUserScopedNotification() {
		NotificationOutboxRepository notificationRepository = mock(NotificationOutboxRepository.class);
		UserAccountRepository userRepository = mock(UserAccountRepository.class);
		UserAccount user = new UserAccount();
		user.setId("user-1");
		user.setEmail("user@example.com");
		user.setStatus(UserStatus.ACTIVE);
		when(notificationRepository.existsById(anyString())).thenReturn(false);
		when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
		NotificationOutboxService service = new NotificationOutboxService(notificationRepository, userRepository);

		service.enqueue("user-1", "booking-confirmed:booking-1", "Booking confirmed", "Your booking is confirmed.");

		verify(notificationRepository).insert(any(NotificationOutboxEntry.class));
	}

	@Test
	void refusesToExposeAnotherUsersNotification() {
		NotificationOutboxRepository notificationRepository = mock(NotificationOutboxRepository.class);
		NotificationOutboxEntry entry = new NotificationOutboxEntry();
		entry.setId("note-1");
		entry.setRecipientUserId("owner");
		entry.setCreatedAt(Instant.now());
		when(notificationRepository.findById("note-1")).thenReturn(Optional.of(entry));
		NotificationOutboxService service = new NotificationOutboxService(
				notificationRepository, mock(UserAccountRepository.class));

		ApiException exception = assertThrows(ApiException.class,
				() -> service.markRead("note-1", "other-user"));

		assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
		assertEquals("NOTIFICATION_ACCESS_DENIED", exception.getCode());
	}
}
