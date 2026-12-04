package de.cak85.gala.receivers;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.preference.PreferenceManager;
import android.provider.Settings;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.util.HashSet;
import java.util.Set;

import de.cak85.gala.R;
import de.cak85.gala.launcher.GameListActivity;

/**
 * Created by ckuster on 27.01.2016.
 */
public class BluetoothDetectionReceiver extends BroadcastReceiver {

	private static final String NOTIFICATION_CHANNEL_ID = "controller_connected";
	private static final int NOTIFICATION_ID = 1;

	@Override
	public void onReceive(Context context, Intent intent) {
		SharedPreferences sharedPref = PreferenceManager.getDefaultSharedPreferences(context);
		if (sharedPref.getBoolean(context.getString(R.string
				.pref_key_bluetooth_detection_service), false)) {
			String action = intent.getAction();
			if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
				final BluetoothDevice bluetoothDevice =
						intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
				if (bluetoothDevice == null) {
					return;
				}
				Set<String> devicesFilter = PreferenceManager.getDefaultSharedPreferences(context)
						.getStringSet(
								context.getString(
										R.string.pref_key_selected_bluetooth_devices),
								new HashSet<String>()
						);
				if (!devicesFilter.isEmpty()) {
					if (devicesFilter.contains(bluetoothDevice.getAddress())) {
						launchGala(context, bluetoothDevice);
					}
				}
			}
		}
	}

	/**
	 * Ab Android 10 dürfen Apps Activities nicht mehr aus dem Hintergrund starten – außer der
	 * Nutzer hat "Über anderen Apps einblenden" erlaubt. Sonst zeigen wir eine Benachrichtigung,
	 * über die Gala geöffnet werden kann.
	 */
	private void launchGala(Context context, BluetoothDevice bluetoothDevice) {
		Intent galaIntent = new Intent(context, GameListActivity.class);
		galaIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
				|| Settings.canDrawOverlays(context)) {
			context.startActivity(galaIntent);
		} else {
			showLaunchNotification(context, galaIntent, bluetoothDevice);
		}
	}

	// Der Broadcast ACL_CONNECTED wird ab Android 12 nur mit BLUETOOTH_CONNECT zugestellt,
	// die Berechtigung ist hier also vorhanden; Benachrichtigungen werden unten geprüft.
	@SuppressLint("MissingPermission")
	private void showLaunchNotification(Context context, Intent galaIntent,
	                                    BluetoothDevice bluetoothDevice) {
		NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
		if (!notificationManager.areNotificationsEnabled()) {
			return;
		}
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID,
					context.getString(R.string.notification_channel_controller),
					NotificationManager.IMPORTANCE_HIGH);
			NotificationManager systemNotificationManager =
					context.getSystemService(NotificationManager.class);
			if (systemNotificationManager != null) {
				systemNotificationManager.createNotificationChannel(channel);
			}
		}

		int flags = PendingIntent.FLAG_UPDATE_CURRENT;
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
			flags |= PendingIntent.FLAG_IMMUTABLE;
		}
		PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, galaIntent, flags);

		String deviceName = bluetoothDevice.getName();
		if (deviceName == null) {
			deviceName = bluetoothDevice.getAddress();
		}

		NotificationCompat.Builder builder =
				new NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
						.setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
						.setContentTitle(context.getString(
								R.string.notification_controller_connected_title, deviceName))
						.setContentText(context.getString(
								R.string.notification_controller_connected_text))
						.setPriority(NotificationCompat.PRIORITY_HIGH)
						.setContentIntent(pendingIntent)
						.setAutoCancel(true);
		notificationManager.notify(NOTIFICATION_ID, builder.build());
	}
}
