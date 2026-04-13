package com.example.lock;

import java.util.Scanner;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.smartcardio.*;
import org.hyperledger.fabric.client.Gateway;
import org.hyperledger.fabric.client.Hash;

public class Main {
public static void main(String[] args) throws Exception {

    //Hyperledger Fabric Network Connection

    // The gRPC client connection should be shared by all Gateway connections to
    // this endpoint.
    var grpcChannel = App.newGrpcConnection();

    var builder = Gateway.newInstance()
      .identity(App.newIdentity())
      .signer(App.newSigner())
      .hash(Hash.SHA256)
      .connection(grpcChannel)
      // Default timeouts for different gRPC calls
      .evaluateOptions(options -> options.withDeadlineAfter(5, TimeUnit.SECONDS)) //5
      .endorseOptions(options -> options.withDeadlineAfter(15, TimeUnit.SECONDS)) //15
      .submitOptions(options -> options.withDeadlineAfter(5, TimeUnit.SECONDS)) //5
      .commitStatusOptions(options -> options.withDeadlineAfter(1, TimeUnit.MINUTES)); //1

    var gateway = builder.connect();
    App myApp = new App(gateway);

    //Only one door lock in example
    String lockID = "door1";

    //Create Valid Keys
    myApp.storeKeys(lockID);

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
      CardChannel cardChannel = card.getBasicChannel();

      // APDU command to get UID
      byte[] getUID = new byte[] {
        (byte)0xFF, (byte)0xCA, 0x00, 0x00, 0x00
      };

      ResponseAPDU response = cardChannel.transmit(new CommandAPDU(getUID));
      byte[] uidBytes = response.getData();

      // Convert UID to string
      StringBuilder uid = new StringBuilder();
      for (byte b : uidBytes) {
        uid.append(String.format("%02X", b));
      }

      String cardUID = uid.toString();
      System.out.println("Card detected");
        
      //int cardNumber = getCardID(cardUID);
      //System.out.println("Card detected: " + cardNumber);
        
      boolean access = myApp.createRecord(cardUID, lockID);

      //  Check access
      if (access) {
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

 
