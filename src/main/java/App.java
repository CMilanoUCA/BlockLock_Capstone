/*
 * Copyright IBM Corp. All Rights Reserved.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.example.lock;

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
  private static final String PEER_ENDPOINT = "192.168.0.151:7051";
  private static final String OVERRIDE_AUTH = "peer0.org1.example.com";

  private final Contract contract;
  private int recordCount = 0;
  private int keyCount = 0;
  private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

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
  public void getAllLocks() throws GatewayException
  {
    System.out.println("\n--> Evaluate Transaction: GetAllLocks, function returns all the current locks on the ledger");

    var result = contract.evaluateTransaction("GetAllLocks");

    System.out.println("*** Result: " + prettyJson(result));
  }

  private boolean getAccess(String recordID) throws GatewayException
  {
    byte[] result = contract.evaluateTransaction("GetAccess", recordID);

    boolean hasAccess = Boolean.parseBoolean(new String(result, StandardCharsets.UTF_8));

    return hasAccess;
  }

  public void countAllRecords() throws GatewayException
  {
    byte[] result = contract.evaluateTransaction("CountAllRecords");
    recordCount = Integer.parseInt(new String(result, StandardCharsets.UTF_8));
  }

  public void countAllLocks() throws GatewayException
  {
    byte[] result = contract.evaluateTransaction("CountAllLocks");
    keyCount = Integer.parseInt(new String(result, StandardCharsets.UTF_8));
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
  public boolean createRecord(String key, String lockID) throws EndorseException, SubmitException, CommitStatusException, CommitException, GatewayException
  {
    Instant time = Instant.now();

    countAllRecords();
    recordCount++;

    String recordID = "record" + recordCount;

    contract.submitTransaction("CreateRecord",
      recordID, lockID, key, time.toString());

    boolean access =  getAccess(recordID);

    System.out.println("Record " + recordID + " created with access " + access);

    return access;
  }

  /**
   * Submit a transaction synchronously, blocking until it has been committed to
   * the ledger.
   */
  private void createLock(String key, String owner, String lockID) throws EndorseException, SubmitException, CommitStatusException, CommitException, GatewayException
  {
    countAllLocks();
    keyCount++;

    lockID += "_" + keyCount;

    contract.submitTransaction("CreateLock", lockID, key, owner);

    System.out.println("Lock created " + lockID + " with key: " + key);
  }

  public void storeKeys(String lockID) throws EndorseException, SubmitException, CommitStatusException, CommitException, GatewayException
  {
    countAllLocks();

    if (keyCount < 2)
    {
      createLock("68BF6CE3", "Tyler Evans", lockID);
      createLock("6822D5E3", "Carson Milano", lockID);
    }
  }

}
