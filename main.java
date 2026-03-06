import com.pi4j.Pi4J;
import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.*;
import com.pi4j.io.pwm.Pwm;
import com.pi4j.io.pwm.PwmType;

public class SmartLockController {

  private Context pi4j;

  private DigitalOutput greenLED;
  private DigitalOutput redLED;

  private Pwm servo;

  public SmartLockController() {

    pi4j = Pi4J.newAutoContext();

    greenLED = pi4j.create(DigitalOutput.newConfigBuilder(pi4j)
      .id("greenLED")
      .address(23)
      .shutdown(DigitalState.LOW)
      .initial(DigitalState.LOW)
      .build());

    redLED = pi4j.create(DigitalOutput.newConfigBuilder(pi4j)
      .id("redLED")
      .address(24)
      .shutdown(DigitalState.LOW)
      .initial(DigitalState.LOW)
      .build());

    servo = pi4j.create(Pwm.newConfigBuilder(pi4j)
      .id("servo")
      .address(18)
      .pwmType(PwmType.HARDWARE)
      .frequency(50)
      .initial(0)
      .build());
  }

  public void unlock() throws InterruptedException {
    System.out.println("Unlocking...");
    servo.on(7.5f);
    Thread.sleep(1000);
  }

  public void lock() throws InterruptedException {
    System.out.println("Locking...");
    servo.on(2.5f);
    Thread.sleep(1000);
  }

  public void validAttempt() throws InterruptedException {
    greenLED.high();
    Thread.sleep(2000);
    greenLED.low();
  }

  public void invalidAttempt() throws InterruptedException {
    redLED.high();
    Thread.sleep(2000);
    redLED.low();
  }

  public static void main(String[] args) throws Exception {

    SmartLockController lock = new SmartLockController();

    lock.unlock();
    lock.validAttempt();

    Thread.sleep(3000);

    lock.lock();
  }
}