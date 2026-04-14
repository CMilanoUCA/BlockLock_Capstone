package com.example.lock;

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

    //These functions are no longer needed, as hard coded ID's are not good for security. Deletion will happen after testing.
  /*public static boolean isAuthorized(String uid) {
    Set<String> allowedUIDs = new HashSet<>(Arrays.asList(
      "68BF6CE3", "6822D5E3"));
    return allowedUIDs.contains(uid);
  }*/

  /*public static int getCardID(String uid) {
    Map<String, Integer> cardMap = new HashMap<>();
    cardMap.put("68BF6CE3", 1);
    cardMap.put("6822D5E3", 2);

    return cardMap.getOrDefault(uid, 3);
  }*/
}
