//Functions for turning a servo motor to lock and unlock the mechanism.
//Also includes functions to illuminate a green and red LED for valid and invalid access attempts.

import com.pi4j.Pi4J;
import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.*;
import com.pi4j.io.pwm.Pwm;

public class SmartLockController {

  private Context pi4j;

  private DigitalOutput greenLED;
  private DigitalOutput redLED;

  private Pwm servo;

  public SmartLockController() {

    pi4j = Pi4J.newAutoContext();

    // Green LED (valid access)
    greenLED = pi4j.create(DigitalOutput.newConfigBuilder(pi4j)
      .id("greenLED")
      .name("Green LED")
      .address(23)
      .shutdown(DigitalState.LOW)
      .initial(DigitalState.LOW)
      .build());

    // Red LED (invalid access)
    redLED = pi4j.create(DigitalOutput.newConfigBuilder(pi4j)
      .id("redLED")
      .name("Red LED")
      .address(24)
      .shutdown(DigitalState.LOW)
      .initial(DigitalState.LOW)
      .build());

    // Servo PWM pin
    servo = pi4j.create(Pwm.newConfigBuilder(pi4j)
      .id("servo")
      .name("Servo Motor")
      .address(18)
      .pwmType(PwmType.HARDWARE)
      .initial(0)
      .build());
  }

  // Unlock the door
  public void unlock() {
    System.out.println("Unlocking...");
    servo.on(7.5f); // rotate servo to unlock position
  }

  // Lock the door
  public void lock() {
    System.out.println("Locking...");
    servo.on(2.5f); // rotate servo to lock position
  }

  // Valid attempt indicator
  public void validAttempt() throws InterruptedException {

    greenLED.high();
    Thread.sleep(2000);
    greenLED.low();
  }

  // Invalid attempt indicator
  public void invalidAttempt() throws InterruptedException {

    redLED.high();
    Thread.sleep(2000);
    redLED.low();
  }

  public static void main(String[] args) throws Exception {

    SmartLockController lock = new SmartLockController();

    // Example usage
    lock.unlock();
    lock.validAttempt();

    Thread.sleep(3000);

    lock.lock();
  }
}