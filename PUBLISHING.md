# Publishing Rita on Google Play

Everything to paste or upload in [Play Console](https://play.google.com/console). Rules were checked on December 26, 2026.

## 1. Create the app

App name **Rita**, default language English (United States), type **App**, **Free**. A free app cannot be made paid later.

## 2. Signing: do this before the first upload

New apps get a key made by Google unless you choose otherwise. Rita should keep its own key, so that Google Play can update copies installed from the website.

1. Start a release under **Testing > Internal testing**, and choose to **change the app signing key** and provide your own copy.
2. Play Console offers a tool (`pepk.jar`), an encryption key and the exact command to run. Fill in:
   - keystore: the file named by `ritaKeystore` in `~/.gradle/gradle.properties`
   - alias: `rita`
   - password: the value of `ritaKeystorePassword` in the same file
3. Upload the file it creates.
4. Compare the SHA-256 fingerprint of the app signing key in Play Console. It must be
   `5B:29:05:39:34:0E:8C:58:D7:50:17:B4:B1:A9:6D:7B:24:95:70:88:FE:E9:B6:96:61:D5:F1:3F:FB:26:E0:06`.

Then upload `rita.aab`.

## 3. Store listing

**App name:** Rita

**Short description** (at most 80 characters):

> A simple drawing app for small children. No ads, no accounts, no internet.

**Full description:**

> Rita is a drawing app for small children. The whole screen is paper, and there are only a few big buttons to learn.
>
> • Draw with a finger, in three pen sizes
> • 14 colors, always visible
> • Fill shapes with a tap
> • Undo mistakes
> • Clear the canvas by holding a button for one second, so it is hard to do by accident
> • A hand resting on the screen is ignored
> • Black paper when the device is in dark mode
> • The drawing is still there the next time you open the app
>
> Rita has no ads, no purchases, no accounts and no tracking, and it does not connect to the internet.
>
> Made for tablets. Works on phones too.

**Graphics**, in `store/`:

| Field | Files |
| --- | --- |
| App icon | `icon.png` |
| Feature graphic | `banner.png` |
| Phone screenshots | `phone-1` to `phone-4` |
| 7-inch and 10-inch tablet screenshots | `tablet-1` to `tablet-4`, the same for both |

**Category:** Art & Design. **Website:** https://bbgse.github.io/rita/

**Contact email:** required, and shown to everyone. Use an address you are happy to make public.

## 4. App content forms

These answers describe version 0.4. Go through them again if Rita gets ads, internet access or new permissions. The wording in Play Console may differ a little.

| Form | Answer |
| --- | --- |
| Privacy policy | https://bbgse.github.io/rita/privacy.html |
| App access | Everything is available without special access |
| Ads | No, the app has no ads |
| Content rating | Not a game. No to violence, sexuality, language, drugs, gambling, user interaction, sharing location and purchases |
| Target age | **5 and under** and **6–8** |
| Data safety | No, the app does not collect or share any user data |
| Advertising ID | No |
| News, health, financial features, government app | No to all |

Choosing children as the target means Google's [Families policy](https://support.google.com/googleplay/android-developer/answer/9893335) applies. For an app without ads, data collection or internet access, that mostly means keeping it that way.

The data safety form counts data the app sends off the device. Rita sends none. Android's own backup may include the drawing; Google's help page does not mention that case, and the privacy policy does.

If a reviewer asks where the privacy policy is in the app: tap the **i** at the top right of an empty canvas.

## 5. Test, then release

1. **Internal testing** first, for the family. Install it on the tablet and check that it updates the copy already there.
2. **Closed testing:** a new personal account needs [at least 12 testers, opted in for 14 days in a row](https://support.google.com/googleplay/android-developer/answer/14151465). Internal testing does not count towards this. Invite 15 or more, by their Google account addresses, and ask them to use the app and send feedback. Google also looks at whether the testers were active.
3. **Apply for production access.** Google asks what the testers said and what you changed, so take notes. The answer usually comes within seven days.

A message for testers:

> Hi! I've made Rita, a small drawing app for children, and Google wants people to test it before I can publish it. Could you help? Open the link, tap "Become a tester", install the app and keep it for at least 14 days. Please let a child draw with it a few times and tell me what was good or annoying. It works on Android tablets and phones and has no ads or tracking.

## Later versions

Raise `versionCode` for every upload, then:

    ./gradlew testReleaseUnitTest bundleRelease assembleRelease

The bundle is `app/build/outputs/bundle/release/app-release.aab`. The tests also draw the screenshots, as `app/build/screenshots/store-*.png`. The icon and the feature graphic are pictures and are not drawn.
