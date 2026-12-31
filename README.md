# TouchLatch

A touch lock for Android whose whole interface is a floating padlock. Lock it, and what is on the screen stays visible
and keeps running, but touches do nothing until you enter your PIN or pattern. For a video in a child's hands, a recipe
on the counter, or a phone in a pocket with the screen on.

## Using it

Opening TouchLatch shows the padlock over whatever is on the screen. Drag it anywhere; it settles on the nearer side.
Tap it for its menu:

- **Lock** blocks touch. The padlock turns gold and closes. You can still drag it.
- **Settings** sets the unlock code, a PIN or a pattern, how long you get to enter it, and how see-through the padlock is.
  You need a code before you can lock. Don't reuse the phone's own PIN.
- **Close** removes the padlock. Open TouchLatch again to bring it back.

While locked, tap the padlock to enter the code. If the right code isn't entered in time, 10 seconds unless you choose
otherwise, the entry goes away and touch stays locked.

## Installing

TouchLatch needs Android 14 or later.

1. Download the APK from the releases page and open it on your phone. Android may ask you to allow installs from the app
   you opened it with.
2. Open TouchLatch. It leads you to the one permission it needs.
3. In accessibility settings, choose TouchLatch and turn it on. The padlock appears.

Android may call this a restricted setting. It restricts it to stop malicious apps, so allow it only for an app you
trust, and get the TouchLatch APK only from this repository. To allow it, open TouchLatch's app info, tap the menu in the
top corner, choose **Allow restricted settings**, and turn the service on again. That choice may only appear after you
have tried once.

## Permissions

TouchLatch is an **accessibility service**. That is the only way an ordinary Android app can hold back every touch,
including the Home and Back gestures and the notification shade. Android's warning for these services is broad. This is
what TouchLatch does with it:

- It shows the padlock over other apps.
- While locked, it receives touches in place of the rest of the phone, and throws away those that aren't for the padlock.
- While locked, Android tells it when a window opens, which can include that window's text. TouchLatch looks only at the
  app and window names and the kind of change, to notice the power menu and emergency calls, and keeps nothing.

It doesn't read what is on your screen, and it has no internet access. The code is kept only as a salted hash.

## What it can't block

- **Buttons.** The power and volume buttons keep working, with everything they do, such as a double press for the camera.
- **The power menu and the phone's emergency screens.** Touch works in them, on purpose and however they were opened, and
  is blocked again when you go to the home screen or another app. The phone app and the notification shade can also stay
  usable, so someone could reach the ordinary phone app this way.
- **The phone's lock screen.** TouchLatch steps aside there so that you can always unlock the phone. Touch is blocked
  again afterward.
- **Voice, keyboards and other devices.** An assistant, a connected keyboard, or a computer controlling the phone can
  still do things.
- **Screen readers.** While one such as TalkBack explores by touch, Android doesn't let TouchLatch receive every touch.
  A see-through layer still blocks apps, but system gestures may work. The code entry isn't made for screen readers: a
  pattern can't be drawn with one, and the time to enter a PIN may be too short. TouchLatch warns you before it locks
  with one on.

**Not tested:** Emergency SOS and government alerts. Don't count on being able to use or dismiss them by touch while
locked.

An incoming call or an alarm can't be answered or stopped by touch while locked. Unlock first, or use the buttons.

If you are stuck, restart the phone: that clears the lock. If the power menu doesn't respond, force a restart with the
buttons. On a Pixel, hold Power for about 30 seconds. On a Samsung Galaxy, hold Volume down and the side button for about
10 seconds. Other phones may use other buttons.

It is a touch lock, not security for your phone. Restarting the phone clears the lock, on purpose. So does a crash of
TouchLatch, or it being stuck for about 5 seconds: touch comes back within seconds, and the padlock when you open
TouchLatch again. Keep using your phone's own screen lock.

## Building

You need JDK 17 and the Android SDK (platform 36).

```
./gradlew testDebugUnitTest assembleDebug
```

For a signed release build, put `storeFile`, `storePassword`, `keyAlias` and `keyPassword` in a properties file, name it
in the `TOUCHLATCH_SIGNING` environment variable (or call it `signing.properties` and keep it here, where git ignores
it), and run `./gradlew assembleRelease`.

The code, in `app/src/main/java/net/alanc/touchlatch`:

- `lock`: the lock's state, its timeout and the stored code
- `unlock`: the ways to unlock; a new one implements `UnlockMethod` and joins `UnlockMethods.all`
- `overlay`: the padlock, its menu and the code entry
- `service`: the accessibility service that ties them together
- `settings`: the setup and settings screens
- `Config.kt` and `res/values/colors.xml`: everything adjustable
