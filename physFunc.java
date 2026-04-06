package com.example.lock;

import com.pi4j.Pi4J;
import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.*;
import com.pi4j.io.pwm.Pwm;
import com.pi4j.io.pwm.PwmType;
import com.pi4j.plugin.pigpio.PiGpioPlugin;
import com.pi4j.plugin.raspberrypi.RaspberryPiPlugin;
import com.pi4j.plugin.raspberrypi.platform.RaspberryPiPlatform;
import com.pi4j.plugin.linuxfs.provider.gpio.digital.LinuxFsDigitalOutputProviderImpl;
import javax.smartcardio.*;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Map;
import java.util.HashMap;


public class SmartLockController {

  // Run a pigs command
  private void runCommand(String command) throws Exception {
    Process p = Runtime.getRuntime().exec(command);
    p.waitFor();
  }

  // LED control
  public void setGPIO(int pin, int value) throws Exception {
    runCommand("pigs w " + pin + " " + value);
  }

  // Servo control (pulse width in microseconds)
  public void setServo(int pin, int pulseWidth) throws Exception {
    runCommand("pigs s " + pin + " " + pulseWidth);
  }

  // Unlock the door
  public void unlock() throws Exception {
    System.out.println("Unlocking...");
    setServo(18, 1500); // middle/unlock position
  }

  // Lock the door
  public void lock() throws Exception {
    System.out.println("Locking...");
    setServo(18, 500); // lock position
  }

  // Valid attempt → green LED
  public void validAttempt() throws Exception {
    setGPIO(23, 1);
    Thread.sleep(2000);
    setGPIO(23, 0);
  }

  // Invalid attempt → red LED
  public void invalidAttempt() throws Exception {
    setGPIO(24, 1);
    Thread.sleep(2000);
    setGPIO(24, 0);
  }

  public static boolean isAuthorized(String uid) {
    Set<String> allowedUIDs = new HashSet<>(Arrays.asList(
      "68BF6CE3", "6822D5E3"));
    return allowedUIDs.contains(uid);
  }

  public static int getCardID(String uid) {
    Map<String, Integer> cardMap = new HashMap<>();
    cardMap.put("68BF6CE3", 1);
    cardMap.put("6822D5E3", 2);

    return cardMap.getOrDefault(uid, 3);
  }

  public static void main(String[] args) throws Exception {

    SmartLockController lock = new SmartLockController();

    // Setup NFC reader
    TerminalFactory factory = TerminalFactory.getDefault();
    List<CardTerminal> terminals = factory.terminals().list();

    if (terminals.isEmpty()) {
      System.out.println("No NFC reader found.");
      return;
    }

    CardTerminal terminal = terminals.get(0);

    System.out.println("Smart Lock Ready - Waiting for card...");

    while (true) {

      // Wait for card
      terminal.waitForCardPresent(0);

      // Connect to card
      Card card = terminal.connect("*");
      CardChannel channel = card.getBasicChannel();

      // APDU command to get UID
      byte[] getUID = new byte[] {
        (byte)0xFF, (byte)0xCA, 0x00, 0x00, 0x00
      };

      ResponseAPDU response = channel.transmit(new CommandAPDU(getUID));
      byte[] uidBytes = response.getData();

      // Convert UID to string
      StringBuilder uid = new StringBuilder();
      for (byte b : uidBytes) {
        uid.append(String.format("%02X", b));
      }

      String cardUID = uid.toString();
      int cardNumber = getCardID(cardUID);
      System.out.println("Card detected: " + cardNumber);

      //  Check access
      if (cardNumber == 1 || cardNumber == 2) {
        System.out.println("Access Granted");
        lock.unlock();
        lock.validAttempt();

        Thread.sleep(3000);
        lock.lock();
      } else {
        System.out.println("Access Denied");
        lock.invalidAttempt();
      }

      // Wait until card is removed before scanning again
      terminal.waitForCardAbsent(0);
    }
  }
}
