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

  // MAIN METHOD example main used for testing
  /*public static void main(String[] args) throws Exception {

    SmartLockController lock = new SmartLockController();

    // Example flow
    lock.unlock();
    lock.validAttempt();

    Thread.sleep(3000);

    lock.lock();
  }
  */
}
