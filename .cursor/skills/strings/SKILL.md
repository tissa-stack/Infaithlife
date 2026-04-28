# Copy / Strings reference

Every user-facing string from the iOS app, ready to drop into `res/values/strings.xml`. Brand spelling enforced everywhere: **InFaith** (capital I, capital F).

## Brand

```xml
<string name="brand_name">InFaith</string>
<string name="brand_tagline">Find God\'s word daily</string>
```

## Tabs

```xml
<string name="tab_home">Home</string>
<string name="tab_bible">Bible</string>
<string name="tab_devotion">Devotion</string>
<string name="tab_profile">Profile</string>
```

## Onboarding

### Step 1 — Read & Listen
```xml
<string name="onb_read_title">Your Bible, always with you</string>
<string name="onb_read_b1">Available offline</string>
<string name="onb_read_b2">Lock-screen audio controls</string>
<string name="onb_read_b3">Save verses, sync across devices</string>
<string name="onb_read_cta">Next</string>
```

### Step 2 — Daily Verse
```xml
<string name="onb_dv_title">Find God\'s word daily</string>
<string name="onb_dv_body">Receive a daily promise of God\'s love and blessings.</string>
<string name="onb_dv_cta_primary">Enable Notifications</string>
<string name="onb_dv_cta_secondary">Not Now</string>
```

### Step 3 — InFaith Alarms
```xml
<string name="onb_alarms_title">Set InFaith alarms</string>
<string name="onb_alarms_body">Create an alarm for any time of day to play religious instrumentals.</string>
<string name="onb_alarms_cta_alarmkit">Enable Alarms</string>
<string name="onb_alarms_cta_alarmkit_secondary">Not Now</string>
<string name="onb_alarms_cta_granted">Finish</string>
<string name="onb_alarms_cta_declined">Open Settings</string>
<string name="onb_alarms_cta_declined_secondary">Skip for now</string>
```

## Home

```xml
<string name="home_greeting_morning">GOOD MORNING</string>
<string name="home_greeting_afternoon">GOOD AFTERNOON</string>
<string name="home_greeting_evening">GOOD EVENING</string>

<string name="home_continue_reading">CONTINUE READING</string>
<string name="home_continue_listening">CONTINUE LISTENING</string>
<string name="home_from_saved">FROM YOUR SAVED VERSES</string>

<string name="home_play_chapter">Play chapter</string>
<string name="home_play">Play</string>
<string name="home_pause">Pause</string>
<string name="home_resume">Resume</string>
<string name="home_audio_unavailable">Audio unavailable</string>

<string name="home_dv_unavailable_title">Today\'s verse is on its way</string>
<string name="home_dv_unavailable_body">Check back soon for today\'s daily promise.</string>

<string name="home_explanation_label">Explanation: </string>

<string name="home_share_text">%1$s\n%2$s\n\n%3$s\n\n— Shared via InFaith App</string>

<string name="home_refer_title">Refer InFaith</string>
<string name="home_refer_body">Your generosity helps our community grow</string>
<string name="home_refer_cta">Refer now</string>
<string name="home_refer_share_text">Check out InFaith App — a daily Bible devotional app for your spiritual journey! Download now.</string>

<string name="home_minutes_left">%1$d min left</string>
<string name="home_seconds_left">%1$ds left</string>
<string name="home_continue">Continue</string>
<string name="home_opened_ago">Opened %1$s</string>

<string name="a11y_calendar_button">Calendar</string>
<string name="a11y_notifications_button">Notifications</string>
<string name="a11y_unread_count">%1$d unread</string>
<string name="a11y_share_verse">Share verse</string>
<string name="a11y_open_chapter">Open %1$s chapter in Bible</string>
```

## Bible

```xml
<string name="bible_title">Bible</string>
<string name="bible_subtitle">Read · Listen · Reflect</string>
<string name="bible_ot">Old Testament</string>
<string name="bible_nt">New Testament</string>
<string name="bible_chapter_n">Chapter %1$d</string>
<string name="bible_chapters_count">%1$d chapters</string>
<string name="bible_listen">Listen</string>
<string name="bible_save_verse">Save</string>
<string name="bible_unsave_verse">Unsave</string>
<string name="bible_copy_reference">Copy reference</string>
<string name="bible_share_verse">Share verse</string>
<string name="bible_open_in_audio">Open in audio player</string>
<string name="bible_add_to_collection">Add to collection…</string>
<string name="bible_search_placeholder">Search the Bible</string>
<string name="bible_recent_searches">Recent</string>
<string name="bible_versions_title">Bible versions</string>
<string name="bible_reader_settings">Reader settings</string>
<string name="bible_reader_font_family">Font</string>
<string name="bible_reader_font_size">Size</string>
```

## Devotion

```xml
<string name="devotion_title">Devotion</string>
<string name="devotion_subtitle">InFaith alarms and journal</string>

<string name="devotion_section_alarms">INFAITH ALARMS</string>
<string name="devotion_section_journal">PRAYER JOURNAL</string>

<string name="devotion_alarms_new">New</string>
<string name="devotion_alarms_empty">Set your first InFaith alarm</string>
<string name="devotion_alarms_total">%1$d InFaith alarms total</string>

<string name="alarm_form_title">InFaith alarm</string>
<string name="alarm_form_label">Label</string>
<string name="alarm_form_repeat">Repeat</string>
<string name="alarm_form_repeat_once">Once</string>
<string name="alarm_form_repeat_daily">Daily</string>
<string name="alarm_form_repeat_weekdays">Weekdays</string>
<string name="alarm_form_repeat_weekends">Weekends</string>
<string name="alarm_form_sound">Sound</string>
<string name="alarm_form_snooze">Snooze</string>
<string name="alarm_form_snooze_duration">Snooze duration</string>
<string name="alarm_form_save">Save</string>
<string name="alarm_form_cancel">Cancel</string>
<string name="alarm_form_delete">Delete</string>
<string name="alarm_form_default_name">InFaith alarm</string>

<string name="journal_title">Prayer Journal</string>
<string name="journal_subtitle">A quiet record</string>
<string name="journal_empty_title">Your journal is private</string>
<string name="journal_empty_body">Write a prayer or note. Just for you.</string>
<string name="journal_open">Open journal</string>
<string name="journal_open_subtitle">Write a prayer or note. Just for you.</string>
<string name="journal_new_entry">New entry</string>
<string name="journal_save_indicator">Saving…</string>
```

## Profile

```xml
<string name="profile_title">Profile</string>
<string name="profile_edit_profile">Edit Profile</string>
<string name="profile_edit_profile_subtitle">Update personal information</string>

<string name="profile_section_account">ACCOUNT</string>
<string name="profile_section_activity">ACTIVITY</string>
<string name="profile_section_subscription">SUBSCRIPTION</string>
<string name="profile_section_settings">SETTINGS</string>

<string name="profile_journal">Prayer Journal</string>
<string name="profile_journal_subtitle">A quiet record</string>
<string name="profile_saved_verses">Saved Verses</string>
<string name="profile_saved_verses_subtitle">Saved lines from spirit</string>

<string name="profile_premium_active">InFaith Premium</string>
<string name="profile_premium_active_subtitle">Active — view &amp; manage</string>
<string name="profile_premium_inactive">InFaith Premium</string>
<string name="profile_premium_inactive_subtitle">Audio Bible, voiced daily verse, more</string>

<string name="profile_change_voice">Change Voice</string>
<string name="profile_change_voice_female">Female (default)</string>
<string name="profile_change_voice_male">Male</string>

<string name="profile_bible_audio">Bible Audio</string>
<string name="profile_bible_audio_subtitle">Verse-number narration</string>
<string name="bible_narration_title">Bible Narration</string>
<string name="bible_narration_plain">Plain</string>
<string name="bible_narration_plain_descriptor">Verse text only</string>
<string name="bible_narration_with_numbers">With verse numbers</string>
<string name="bible_narration_with_numbers_descriptor">Speaks \"One,\" \"Two\" before each verse</string>
<string name="bible_narration_save_failed">Couldn\'t save. Try again.</string>

<string name="profile_privacy">Privacy Settings</string>
<string name="profile_faqs">FAQs</string>
<string name="profile_about">About</string>

<string name="profile_logout">Logout</string>
<string name="profile_logout_alert_title">Sign out?</string>
<string name="profile_logout_alert_body">You\'ll be signed out of your account. Saved verses sync first.</string>
<string name="profile_logout_alert_action">Sign out</string>
<string name="profile_logout_alert_cancel">Cancel</string>
<string name="profile_logout_working">Sign out…</string>

<string name="profile_subscription_title">InFaith Premium</string>
<string name="profile_subscription_manage">Manage subscription</string>

<string name="profile_login_overlay_title">Sign in to view your profile</string>
<string name="profile_login_overlay_body">Save verses, sync across devices</string>
<string name="profile_login_overlay_continue">Continue browsing</string>
```

## Auth

```xml
<string name="auth_continue_google">Continue with Google</string>
<string name="auth_continue_guest">Continue as guest</string>

<string name="auth_name_title">What should we call you?</string>
<string name="auth_name_placeholder">Full name</string>

<string name="auth_interests_title">What brought you here?</string>
<string name="auth_interests_subtitle">Pick a few — we\'ll personalize your daily verse.</string>

<string name="auth_failed_title">Sign-in failed</string>
<string name="auth_failed_body">Couldn\'t sign you in. Check your connection and try again.</string>
<string name="auth_failed_deactivated">Your account has been deactivated</string>
<string name="auth_guest_failed">Couldn\'t start a guest session. Check your connection and try again.</string>
```

## Paywall

```xml
<string name="paywall_headline">Unlock InFaith Premium</string>
<string name="paywall_headline_audio">Unlock the audio Bible</string>
<string name="paywall_subtitle">Listen to scripture anywhere. Voiced daily verse. Cross-device sync.</string>

<string name="paywall_feature_audio">Listen to every chapter, voiced</string>
<string name="paywall_feature_dv_audio">Voiced daily verse with one tap</string>
<string name="paywall_feature_sync">Sync across all your devices</string>
<string name="paywall_feature_collections">Save unlimited verses, organize into collections</string>
<string name="paywall_feature_cancel">Cancel anytime</string>

<string name="paywall_continue">Continue</string>
<string name="paywall_start_trial">Start free trial</string>
<string name="paywall_working">Working…</string>
<string name="paywall_restore">Restore purchases</string>
<string name="paywall_restored_title">Restored</string>
<string name="paywall_restored_body">Your subscription is active again. Welcome back.</string>
<string name="paywall_restore_great">Great</string>
<string name="paywall_legal">Subscriptions auto-renew. Cancel anytime from your subscription settings inside the app.</string>

<string name="paywall_yearly_label">Yearly</string>
<string name="paywall_monthly_label">Monthly</string>
<string name="paywall_yearly_price_format">%1$s/yr</string>
<string name="paywall_monthly_price_format">%1$s/mo</string>
<string name="paywall_intro_offer_format">%1$s free, then %2$s</string>
<string name="paywall_best_value">Best value</string>
```

## Calendar

```xml
<string name="calendar_title">Calendar</string>
<string name="calendar_subtitle">Dive into stories</string>
<string name="calendar_unavailable_offline">Calendar unavailable offline</string>
```

## Notifications

```xml
<string name="notifications_title">Notifications</string>
<string name="notifications_subtitle">Recent activity</string>
<string name="notifications_empty_title">All caught up</string>
<string name="notifications_mark_all_read">Mark all read</string>
```

## Errors / generic

```xml
<string name="error_generic">Something went wrong. Try again.</string>
<string name="error_offline">You\'re offline. Some features may be limited.</string>
<string name="error_session_expired">Session expired. Please sign in again.</string>
<string name="error_premium_required">This feature requires InFaith Premium.</string>
<string name="error_payment_failed">Couldn\'t complete the purchase. Try again.</string>
<string name="error_payment_pending">Purchase pending — we\'ll unlock automatically when approved.</string>

<string name="action_ok">OK</string>
<string name="action_cancel">Cancel</string>
<string name="action_retry">Retry</string>
<string name="action_dismiss">Dismiss</string>
<string name="action_done">Done</string>
<string name="action_save">Save</string>
<string name="action_delete">Delete</string>
<string name="action_back">Back</string>
```

## Localization notes

- The iOS app's `Localizable.xcstrings` has English baseline only. If/when other languages ship, mirror the keys here in `values-{locale}/strings.xml`.
- Brand name **must not be translated**: keep "InFaith" in every locale.
- Verse text comes from the API (already localized per `language_code`); don't bundle.
