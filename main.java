import com.pi4j.Pi4J;
import com.pi4j.context.Context;
import com.pi4j.io.gpio.digital.*;
import com.pi4j.io.pwm.Pwm;
import Java.util.Scanner;

public class SmartLockController {

  private Context pi4j;

  private DigitalOutput greenLED;
  private DigitalOutput redLED;

  private Pwm servo;

  public SmartLockController() {

   pi4j = Pi4J.newAutoContext();

    // Green LED (valid attempt)
    greenLED = pi4j.create(DigitalOutput.newConfigBuilder(pi4j)
      .id("greenLED")
      .name("Green LED")
      .address(23) // BCM pin
      .shutdown(DigitalState.LOW)
      .initial(DigitalState.LOW)
      .build());

    // Red LED (invalid attempt)
    redLED = pi4j.create(DigitalOutput.newConfigBuilder(pi4j)
      .id("redLED")
      .name("Red LED")
      .address(24) // BCM pin
      .shutdown(DigitalState.LOW)
      .initial(DigitalState.LOW)
      .build());

    // Servo PWM pin
    servo = pi4j.create(Pwm.newConfigBuilder(pi4j)
      .id("servo")
      .name("Servo Motor")
      .address(18) // BCM pin
      .pwmType(PwmType.HARDWARE)
      .initial(0)
      .shutdown(0)
      .build());

  }

  // Unlock the door
  public void unlock() {
    System.out.println("Unlocking...");
    servo.on(7.5f); // adjust for your servo’s unlock position
  }

  // Lock the door
  public void lock() {
    System.out.println("Locking...");
    servo.on(2.5f); // adjust for your servo’s lock position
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

  // Clean up resources
  public void shutdown() {
    System.out.println("Shutting down Smart Lock Controller...");
    if (pi4j != null) {
      pi4j.shutdown();
    }
  }


  public static void main(String[] args) throws Exception {
    SmartLockController lock = new SmartLockController();
    Scanner scanner = new Scanner(System.in);
    boolean running = true;

    //Hyperledger Fabric Network Connection

    // The gRPC client connection should be shared by all Gateway connections to
    // this endpoint.
    var channel = App.newGrpcConnection();

    var builder = Gateway.newInstance()
      .identity(App.newIdentity())
      .signer(App.newSigner())
      .hash(Hash.SHA256)
      .connection(channel)
      // Default timeouts for different gRPC calls
      .evaluateOptions(options -> options.withDeadlineAfter(5, TimeUnit.SECONDS))
      .endorseOptions(options -> options.withDeadlineAfter(15, TimeUnit.SECONDS))
      .submitOptions(options -> options.withDeadlineAfter(5, TimeUnit.SECONDS))
      .commitStatusOptions(options -> options.withDeadlineAfter(1, TimeUnit.MINUTES));

    var gateway = builder.connect()
    App myApp = new App(gateway);

    //Only one door lock in example
    String lockID = "door1";

    //Create Valid Keys
    myApp.storeKeys(lockID);

    // Main Menu to test functions
    System.out.println("\n========================================");
    System.out.println("   BLOCKLOCK FUNCTION TEST MENU");
    System.out.println("========================================");
    System.out.println("Device Status: Connected");
    System.out.println("- Green LED: GPIO 23");
    System.out.println("- Red LED: GPIO 24");
    System.out.println("- Servo Motor: GPIO 18");
    System.out.println("========================================\n");

    while (running) {
      try {
        System.out.println("\n--- MAIN MENU ---");
        System.out.println("1. Unlock Door");
        System.out.println("2. Lock Door");
        System.out.println("3. Simulate Valid Access Attempt");
        System.out.println("4. Simulate Invalid Access Attempt");
        System.out.println("5. Complete Access Sequence (Valid)");
        System.out.println("6. Complete Access Sequence (Invalid)");
        System.out.println("7. Test All Functions Sequentially");
        System.out.println("8. Exit");
        System.out.print("\nEnter your choice (1-8): ");

        if (scanner.hasNextInt()) {
          int choice = scanner.nextInt();
          scanner.nextLine(); // Consume newline
          System.out.println(); // Empty line for formatting

          switch (choice) {
            // Unlock Door
            case 1:
              System.out.println("Executing: Unlock Door");
              lock.unlock();
              System.out.println("Door unlocked successfully!");
              break;

            // Lock Door
            case 2:
              System.out.println("Executing: Lock Door");
              lock.lock();
              System.out.println("Door locked successfully!");
              break;

            // Simulate Valid Access Attempt
            case 3:
              System.out.println("Executing: Valid Access Attempt");
              lock.validAttempt();
              System.out.println("Valid access sequence completed!");
              break;

            // Simulate Inalid Access Attempt
            case 4:
              System.out.println("Executing: Invalid Access Attempt");
              lock.invalidAttempt();
              System.out.println("Invalid access sequence completed!");
              break;

            // Complete Valid Access Sequence
            case 5:
              System.out.println("Executing: Complete Valid Access Sequence");
              System.out.println("1. Unlocking door...");
              lock.unlock();
              Thread.sleep(500);

              System.out.println("2. Indicating valid access...");
              lock.validAttempt();

              System.out.println("3. Door is now open for 3 seconds...");
              Thread.sleep(3000);

              System.out.println("4. Locking door...");
              lock.lock();
              System.out.println("Complete valid access sequence finished!");
              break;

            // Complete Invalid Access Sequence
            case 6:
              System.out.println("Executing: Complete Invalid Access Sequence");
              System.out.println("1. Attempting to unlock...");
              lock.unlock();
              Thread.sleep(500);

              System.out.println("2. Indicating invalid access...");
              lock.invalidAttempt();

              System.out.println("3. Door remains locked...");
              Thread.sleep(2000);

              System.out.println("4. Returning to locked state...");
              lock.lock();
              System.out.println("Complete invalid access sequence finished!");
              break;

            // Execute All Functions
            case 7:
              System.out.println("Executing: All Functions Test");
              System.out.println("Testing all functions sequentially:\n");

              System.out.println("Test 1/5: Unlocking...");
              lock.unlock();
              Thread.sleep(1000);

              System.out.println("\nTest 2/5: Valid Access...");
              lock.validAttempt();
              Thread.sleep(500);

              System.out.println("\nTest 3/5: Invalid Access...");
              lock.invalidAttempt();
              Thread.sleep(500);

              System.out.println("\nTest 4/5: Locking...");
              lock.lock();
              Thread.sleep(1000);

              System.out.println("\nTest 5/5: Final valid access after lock...");
              lock.validAttempt();

              System.out.println("\n✓ All functions tested successfully!");
              break;

            // Exit Program
            case 8:
              System.out.println("Exiting BlockLock Function Test Menu...");
              running = false;
              break;

            default:
              System.out.println("Invalid choice. Please enter a number between 1 and 8.");
          }
        } else {
          System.out.println("Invalid input. Please enter a number.");
          scanner.nextLine(); // Clears invalid input
        }

        if (running && choice != 8) {
          System.out.println("\nPress Enter to continue...");
          scanner.nextLine();
        }

      } catch (InterruptedException e) {
        System.err.println("Error: Operation interrupted - " + e.getMessage());
      } catch (Exception e) {
        System.err.println("Error: " + e.getMessage());
      }
    }

    scanner.close();
    lock.shutdown();
    System.out.println("\nProgram terminated. Goodbye!");
  }
}