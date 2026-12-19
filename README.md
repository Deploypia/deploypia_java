# Deploypia Java SDK

A Java 11 client for Deploypia Storage. It has no dependencies.

## API Documentation

For the underlying REST API, endpoints and authentication, see the official documentation:

- Examples: https://docs.deploypia.com/storage/api-examples/
- Storage API: https://docs.deploypia.com/storage/overview/

## Features

- File Management: Upload, list, move and delete files in folders.
- Picture Links: Build resized links with width, height, fit and format, with no network call.
- Signed Uploads: Your server makes a short-lived upload token, so the API key never reaches a browser or an app.
- Error Handling: Non-success responses throw `DeploypiaApiError` with the HTTP status and the raw response body.

## API Key

Make an API key in the Deploypia dashboard under Settings, Account keys. It needs developer mode, which asks for a saved card.

## Installation

Add the dependency with Maven:

```xml
<dependency>
  <groupId>com.deploypia</groupId>
  <artifactId>deploypia_java</artifactId>
  <version>0.0.1</version>
</dependency>
```

## Quick Start

### Initialize the Client

```java
import deploypia.DeploypiaClient;

DeploypiaClient client = new DeploypiaClient("https://www.deploypia.com/api/v1", "your-api-key");
```

### Upload a File

```java
byte[] bytes = Files.readAllBytes(Path.of("cover.png"));
StoredFile file = client.storage.upload(bytes, "blog", "cover.png");
System.out.println(file.id + " " + file.url + " " + file.size + " " + file.type);
```

### List, Move and Delete

```java
ListResult page = client.storage.list("blog", null, 20, null);
client.storage.move(page.items.get(0).id, "archive");
client.storage.delete(page.items.get(0).id);
```

### Build a Picture Link

```java
String link = client.url(file.id, 400, 300, "cover", "webp");
```

### Make an Upload Token

On your server, make a short-lived token and give only the token to the browser or the app.

```java
UploadToken token = client.storage.createUploadToken("avatars", null, 300, null);
// elsewhere, with no key:
client.storage.uploadWithToken(token.token, bytes, null, null);
```

## Error Handling

```java
try {
    client.storage.upload(bytes, null, null);
} catch (DeploypiaApiError e) {
    System.err.println(e.getStatus() + " " + e.getMessage() + " " + e.getBody());
}
```

`402` means no saved card, `428` means the Storage rules are not confirmed, and `413` means the file or the account is over its limit.

## Tests

```bash
mvn test
```

Set `DEPLOYPIA_TEST_KEY` to also run one live smoke test.

## License

MIT
