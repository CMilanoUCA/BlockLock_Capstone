/*
 * Copyright IBM Corp. All Rights Reserved.
 *
 * SPDX-License-Identifier: Apache-2.0
 */

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import io.grpc.Grpc;
import io.grpc.ManagedChannel;
import io.grpc.TlsChannelCredentials;
import org.hyperledger.fabric.client.CommitException;
import org.hyperledger.fabric.client.CommitStatusException;
import org.hyperledger.fabric.client.Contract;
import org.hyperledger.fabric.client.EndorseException;
import org.hyperledger.fabric.client.Gateway;
import org.hyperledger.fabric.client.GatewayException;
import org.hyperledger.fabric.client.Hash;
import org.hyperledger.fabric.client.SubmitException;
import org.hyperledger.fabric.client.identity.Identities;
import org.hyperledger.fabric.client.identity.Identity;
import org.hyperledger.fabric.client.identity.Signer;
import org.hyperledger.fabric.client.identity.Signers;
import org.hyperledger.fabric.client.identity.X509Identity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.InvalidKeyException;
import java.security.cert.CertificateException;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

public final class App
{
  private static final String MSP_ID = System.getenv().getOrDefault("MSP_ID", "Org1MSP");
  private static final String CHANNEL_NAME = System.getenv().getOrDefault("CHANNEL_NAME", "mychannel");
  private static final String CHAINCODE_NAME = System.getenv().getOrDefault("CHAINCODE_NAME", "basic");

  // Path to crypto materials.
  private static final Path CRYPTO_PATH = Paths.get("organizations/peerOrganizations/org1.example.com");
  // Path to user certificate.
  private static final Path CERT_DIR_PATH = CRYPTO_PATH.resolve(Paths.get("users/User1@org1.example.com/msp/signcerts"));
  // Path to user private key directory.
  private static final Path KEY_DIR_PATH = CRYPTO_PATH.resolve(Paths.get("users/User1@org1.example.com/msp/keystore"));
  // Path to peer tls certificate.
  private static final Path TLS_CERT_PATH = CRYPTO_PATH.resolve(Paths.get("peers/peer0.org1.example.com/tls/ca.crt"));

  // Gateway peer end point.
  private static final String PEER_ENDPOINT = "10.252.4.50:7051";
  private static final String OVERRIDE_AUTH = "peer0.org1.example.com";

  private final Contract contract;
  private int recordCount = 0;
  private boolean hasAccess = false;
  private int keyCount = 0;
  private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

  /* public static void main(final String[] args) throws Exception
  {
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

    try (var gateway = builder.connect())
    {
      String lock = "door1";
      App myApp = new App(gateway);
      myApp.countAllRecords();
      myApp.countAllLocks();
      myApp.createLock("A1", "Tyler Evans", lock);
      myApp.createLock("B2", "Carson Milano", lock);
      String recordID1 = myApp.createRecord("A2", lock);
      myApp.getAccess(recordID1);
      myApp.createRecord("A1", lock);
      myApp.getAccess(myApp.createRecord("B1", lock));
      myApp.createRecord("B2", lock);
      myApp.getAllRecords();
      myApp.getAllLocks();
    }
    finally {
      channel.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
    }
  }
   */

  public static ManagedChannel newGrpcConnection() throws IOException
  {
    var credentials = TlsChannelCredentials.newBuilder()
      .trustManager(TLS_CERT_PATH.toFile())
      .build();
    return Grpc.newChannelBuilder(PEER_ENDPOINT, credentials)
      .overrideAuthority(OVERRIDE_AUTH)
      .build();
  }

  public static Identity newIdentity() throws IOException, CertificateException
  {
    try (var certReader = Files.newBufferedReader(getFirstFilePath(CERT_DIR_PATH)))
    {
      var certificate = Identities.readX509Certificate(certReader);
      return new X509Identity(MSP_ID, certificate);
    }
  }

  public static Signer newSigner() throws IOException, InvalidKeyException
  {
    try (var keyReader = Files.newBufferedReader(getFirstFilePath(KEY_DIR_PATH)))
    {
      var privateKey = Identities.readPrivateKey(keyReader);
      return Signers.newPrivateKeySigner(privateKey);
    }
  }

  private static Path getFirstFilePath(Path dirPath) throws IOException
  {
    try (var keyFiles = Files.list(dirPath))
    {
      return keyFiles.findFirst().orElseThrow();
    }
  }

  public App(final Gateway gateway)
  {
    // Get a network instance representing the channel where the smart contract is
    // deployed.
    var network = gateway.getNetwork(CHANNEL_NAME);

    // Get the smart contract from the network.
    contract = network.getContract(CHAINCODE_NAME);
  }

  /**
   * Evaluate a transaction to query ledger state.
   */
  public void getAllRecords() throws GatewayException
  {
    System.out.println("\n--> Evaluate Transaction: GetAllRecords, function returns all the current records on the ledger");

    var result = contract.evaluateTransaction("GetAllRecords");

    System.out.println("*** Result: " + prettyJson(result));
  }

  /**
   * Evaluate a transaction to query ledger state.
   */
  private void getAllLocks() throws GatewayException
  {
    System.out.println("\n--> Evaluate Transaction: GetAllLocks, function returns all the current locks on the ledger");

    var result = contract.evaluateTransaction("GetAllLocks");

    System.out.println("*** Result: " + prettyJson(result));
  }

  private void getAccess(String recordID) throws GatewayException
  {
    byte[] result = contract.evaluateTransaction("GetAccess", recordID);
    hasAccess = Boolean.parseBoolean(new String(result, StandardCharsets.UTF_8));

    if (hasAccess) {
      System.out.println("Access granted!");
    } else {
      System.out.println("Access denied!");
    }
  }

  private void countAllRecords() throws GatewayException
  {
    byte[] result = contract.evaluateTransaction("CountAllRecords");
    recordCount = Integer.parseInt(new String(result, StandardCharsets.UTF_8));
    System.out.println("Record count:" + recordCount);
  }

  private void countAllLocks() throws GatewayException
  {
    byte[] result = contract.evaluateTransaction("CountAllLocks");
    keyCount = Integer.parseInt(new String(result, StandardCharsets.UTF_8));
    System.out.println("Key count:" + keyCount);
  }

  private String prettyJson(final byte[] json)
  {
    return prettyJson(new String(json, StandardCharsets.UTF_8));
  }

  private String prettyJson(final String json)
  {
    var parsedJson = JsonParser.parseString(json);
    return gson.toJson(parsedJson);
  }

  /**
   * Submit a transaction synchronously, blocking until it has been committed to
   * the ledger.
   */
  private String createRecord(String key, String lockID) throws EndorseException, SubmitException, CommitStatusException, CommitException, GatewayException
  {
    System.out.println("\n--> Submit Transaction: CreateRecord, creates new record with ID, lock, key, owner, time and access arguments");

    Instant time = Instant.now();

    recordCount += 1;
    String recordID = "record" + recordCount;

    contract.submitTransaction("CreateRecord",
      recordID, lockID, key, time.toString());

    System.out.println("Record created: " + recordID);

    System.out.println("*** All transactions committed successfully");

    return recordID;
  }

  /**
   * Submit a transaction synchronously, blocking until it has been committed to
   * the ledger.
   */
  private void createLock(String key, String owner, String lockID) throws EndorseException, SubmitException, CommitStatusException, CommitException, GatewayException
  {
    System.out.println("\n--> Submit Transaction: CreateLock, creates new valid key with keyID, lock, and owner arguments");

    keyCount += 1;
    lockID += "_" + keyCount;

    contract.submitTransaction("CreateLock", lockID, key, owner);
    System.out.println("Lock created " + lockID + " with key: " + key);
  }

}