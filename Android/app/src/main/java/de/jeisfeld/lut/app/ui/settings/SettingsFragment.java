package de.jeisfeld.lut.app.ui.settings;

import android.content.Context;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import de.jeisfeld.lut.app.MainActivity;
import de.jeisfeld.lut.app.R;
import de.jeisfeld.lut.app.util.DialogUtil;
import de.jeisfeld.lut.bluetooth.message.ShutdownMessage;

/**
 * Fragment for settings.
 */
public class SettingsFragment extends PreferenceFragmentCompat {
	@Override
	public final void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
		setPreferencesFromResource(R.xml.preferences, rootKey);
		configureBatteryOptimizationButton();
		configureShutdownButton();
	}

	/**
	 * Configure the button for battery optimization.
	 */
	private void configureBatteryOptimizationButton() {
		Preference batteryOptimizationPreference = findPreference(getString(R.string.key_pref_dummy_setting_battery_optimizations));
		assert batteryOptimizationPreference != null;
		batteryOptimizationPreference.setOnPreferenceClickListener(preference -> {
			Uri packageUri = Uri.fromParts("package", requireContext().getPackageName(), null);
			try {
				// AOSP's app battery page (including "Allow background usage"). This action is
				// hidden from the public SDK and may be absent or protected on other devices.
				startActivity(new Intent("android.settings.VIEW_ADVANCED_POWER_USAGE_DETAIL", packageUri));
				return true;
			}
			catch (ActivityNotFoundException | SecurityException e) {
				// Fall back to the public settings actions.
			}
			if (!isIgnoringBatteryOptimizations()) {
				try {
					startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri));
					return true;
				}
				catch (ActivityNotFoundException | SecurityException e) {
					// Some devices do not provide the exemption prompt. Use app settings instead.
				}
			}
			// The global optimization list does not reliably expose this app on recent Android versions.
			startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri));
			return true;
		});
	}

	@Override
	public final void onResume() {
		super.onResume();
		Preference preference = findPreference(getString(R.string.key_pref_dummy_setting_battery_optimizations));
		assert preference != null;
		preference.setSummary(isIgnoringBatteryOptimizations()
				? R.string.pref_summary_battery_optimizations_exempt
				: R.string.pref_summary_battery_optimizations_enabled);
	}

	/**
	 * Check the current exemption again after returning from system settings.
	 *
	 * @return Whether this app is exempt from battery optimizations.
	 */
	private boolean isIgnoringBatteryOptimizations() {
		PowerManager pm = (PowerManager) requireContext().getSystemService(Context.POWER_SERVICE);
		return pm.isIgnoringBatteryOptimizations(requireContext().getPackageName());
	}

	/**
	 * Configure the shutdown button.
	 */
	private void configureShutdownButton() {
		Preference shutdownPreference = findPreference(getString(R.string.key_pref_dummy_shutdown_raspi));
		assert shutdownPreference != null;
		shutdownPreference.setOnPreferenceClickListener(preference -> {
			MainActivity mainActivity = (MainActivity) getActivity();
			assert mainActivity != null;
			DialogUtil.displayConfirmationMessage(mainActivity, dialog -> {
				mainActivity.writeBluetoothMessage(new ShutdownMessage());
				mainActivity.finish();
			}, null, R.string.button_cancel, R.string.button_shutdown, R.string.message_dialog_confirmation_shutdown);
			return true;
		});
	}
}
