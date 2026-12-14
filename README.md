# COMP301 – Software Architectures: gRPC Product Service

**Assignment:** Building a gRPC-Based Product Service (Student Laboratory)

| Student name(s) | Student number(s) |
| --------------- | ----------------- |
| Onur Küçük      | _20241604013_     |

A standalone Product Service built with gRPC Java and Protocol Buffers. A separate server and client
communicate over `localhost:9090` using unary and server-streaming RPCs. Products live in an in-memory
repository. No database, Spring Boot or Docker is used.

## Prerequisites

- JDK 21 (`java -version`)
- Maven 3.9.x or a compatible Maven 3.x (`mvn -version`)
- Internet access on the first build, so Maven can download dependencies and the `protoc` / `protoc-gen-grpc-java` executables

Pinned versions (see `pom.xml`): gRPC Java `1.86.0`, Protocol Buffers `3.25.9`, `protobuf-maven-plugin` `0.6.1`, `os-maven-plugin` `1.7.1`.

## Project structure

```
src/main/proto/product.proto                                         Protobuf contract
src/main/java/com/example/product/repository/ProductRepository.java  In-memory data (8 products)
src/main/java/com/example/product/server/ProductServiceImpl.java     RPC implementations
src/main/java/com/example/product/server/ProductServer.java          Server on port 9090
src/main/java/com/example/product/client/ProductClient.java          Client / test driver
```

## Protobuf contract (`product.proto`)

- `syntax = "proto3"`, package `product`
- `java_package = "com.example.product"`, `java_multiple_files = true`, `java_outer_classname = "ProductProto"`

| Message               | Fields                                                                                                                                                                       |
| --------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `Product`             | `int32 product_id = 1`, `string name = 2`, `string description = 3`, `double price = 4`, `bool available = 5`, `string category = 6`, `float rating = 7` (added in Task 5.2) |
| `ProductRequest`      | `int32 product_id = 1`                                                                                                                                                       |
| `ProductListRequest`  | (empty)                                                                                                                                                                      |
| `ProductListResponse` | `repeated Product products = 1`                                                                                                                                              |

```proto
service ProductService {
  rpc GetProduct (ProductRequest) returns (Product);                           // unary
  rpc GetAvailableProducts (ProductListRequest) returns (ProductListResponse); // unary
  rpc StreamProducts (ProductListRequest) returns (stream Product);            // server streaming
}
```

## Sample data

| ID  | Name                | Category    | Price    | Available | Rating |
| --- | ------------------- | ----------- | --------:| --------- | ------:|
| 101 | Wireless Headphones | Electronics | 1499.90  | yes       | 4.6    |
| 102 | Smartphone X12      | Electronics | 18999.00 | yes       | 4.4    |
| 103 | 4K Monitor          | Electronics | 8499.50  | no        | 4.2    |
| 201 | Clean Code          | Books       | 650.00   | yes       | 4.8    |
| 202 | Design Patterns     | Books       | 720.00   | no        | 4.7    |
| 301 | Coffee Maker        | Home        | 2299.00  | yes       | 4.1    |
| 302 | Desk Lamp           | Home        | 549.99   | yes       | 3.9    |
| 401 | Leather Wallet      | Accessories | 399.00   | no        | 4.0    |

## Build

From the project root:

```bash
mvn clean compile
```

This generates the Protobuf message classes and gRPC stubs under `target/generated-sources/` and compiles the project.
Generated files are not edited by hand and are not committed.

## Run

Host/port: **localhost:9090**. Open two terminals in the project root.

**Terminal 1 – server**

```bash
mvn exec:java -Dexec.mainClass="com.example.product.server.ProductServer"
```

Wait until it prints `ProductServer started on localhost:9090`.

**Terminal 2 – client**

```bash
mvn exec:java -Dexec.mainClass="com.example.product.client.ProductClient"
```

Stop the server with `Ctrl+C`. A shutdown hook stops it gracefully.

### Deadline test (Task 4.3)

The client calls `GetProduct` with `stub.withDeadlineAfter(2, TimeUnit.SECONDS)`. To see the deadline expire, start the server
with the controlled artificial delay turned on. `GetProduct` then sleeps for 3 seconds:

```bash
mvn exec:java -Dexec.mainClass="com.example.product.server.ProductServer" -DsimulateDelay=true
```

Then run the client as usual. The delay is **disabled by default**, so the normal demonstration is unaffected.

## What the client demonstrates

| Task | Behaviour                                                                                                                                                    |
| ---- | ------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| 4.1  | `GetProduct` for IDs 101, 201, 301 and `GetAvailableProducts` using a blocking stub. The channel is closed in a `finally` block.                             |
| 4.2  | `GetProduct(999)` is caught as a `StatusRuntimeException` and the status is checked to be `NOT_FOUND`                                                        |
| 4.3  | `GetProduct(102)` with a 2-second deadline. `DEADLINE_EXCEEDED` is caught and reported.                                                                      |
| 4.4  | `StreamProducts` through the blocking stub's `Iterator`. Each product is printed with a timestamp as soon as it arrives. The server sends them 500 ms apart. |
| 5.1  | Serializes `ProductRequest(productId=150)`, prints the bytes in hex and parses them back                                                                     |
| 5.2  | The `rating` field is shown for every product                                                                                                                |

## Task 5.1 – Serialization output

```
=== Task 5.1 - Protobuf serialization / deserialization ===
Serialized ProductRequest(productId=150): 08 96 01
Decoded productId: 150
VERIFIED: decoded ID is 150
```

`08` is the tag (field number 1, wire type 0 = varint): `(1 << 3) | 0 = 0x08`. `96 01` is the varint encoding of 150:
the low 7 bits `0010110` with the continuation bit set give `0x96`, and the remaining bit gives `0x01`.

## Sample client output (normal run)

```
=== Task 4.1 - GetProduct (unary) for existing IDs ===
Product 101
  name        : Wireless Headphones
  description : Bluetooth over-ear headphones with noise cancelling
  price       : 1499.90
  available   : true
  category    : Electronics
  rating      : 4.6
...

=== Task 4.1 - GetAvailableProducts (unary, one list response) ===
Received 5 available products:
101 | Wireless Headphones  | Electronics |   1499.90 | available=true  | rating=4.6
102 | Smartphone X12       | Electronics |  18999.00 | available=true  | rating=4.4
201 | Clean Code           | Books       |    650.00 | available=true  | rating=4.8
301 | Coffee Maker         | Home        |   2299.00 | available=true  | rating=4.1
302 | Desk Lamp            | Home        |    549.99 | available=true  | rating=3.9

=== Task 4.2 - Error handling (unknown product ID 999) ===
Caught StatusRuntimeException
  status code : NOT_FOUND
  description : Product with ID 999 was not found
  VERIFIED: status is NOT_FOUND

=== Task 4.3 - GetProduct with a two-second deadline ===
Response received within the deadline:
Product 102
...

=== Task 4.4 - StreamProducts (server streaming) ===
[07:25:16.433] received #1: 101 | Wireless Headphones  | Electronics |   1499.90 | available=true  | rating=4.6
[07:25:16.938] received #2: 102 | Smartphone X12       | Electronics |  18999.00 | available=true  | rating=4.4
[07:25:17.436] received #3: 201 | Clean Code           | Books       |    650.00 | available=true  | rating=4.8
[07:25:17.941] received #4: 301 | Coffee Maker         | Home        |   2299.00 | available=true  | rating=4.1
[07:25:18.441] received #5: 302 | Desk Lamp            | Home        |    549.99 | available=true  | rating=3.9
Stream completed. Total products received: 5

Channel closed.
```

Deadline run (server started with `-DsimulateDelay=true`):

```
=== Task 4.3 - GetProduct with a two-second deadline ===
Caught StatusRuntimeException: DEADLINE_EXCEEDED
  The server did not answer within 2 seconds; the call was cancelled.
  description : CallOptions deadline exceeded after 1.999909909s. ...
```

## Schema evolution (Task 5.2)

`float rating = 7` was added to `Product` with the next unused field number. No existing field number was changed or reused.
Old clients that do not know field 7 simply ignore it. New clients reading old messages see the default value `0.0`.

## Verification checklist

- [x] `mvn clean compile` builds from a clean checkout
- [x] Server starts on localhost:9090 and the client connects
- [x] Unary lookup returns existing products; unknown ID returns `NOT_FOUND`
- [x] Two-second deadline configured; `DEADLINE_EXCEEDED` handled (tested with `-DsimulateDelay=true`)
- [x] `GetAvailableProducts` returns only available products
- [x] `StreamProducts` sends available products individually
- [x] `ProductRequest` with ID 150 serializes to `08 96 01` and parses back to 150
- [x] `rating` field generated, populated and displayed

## Incomplete features

None. All required tasks are implemented.
