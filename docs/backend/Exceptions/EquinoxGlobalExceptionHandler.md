`EquinoxGlobalExceptionHandler` is the point where backend failures become HTTP responses. Services
and controllers only throw an exception describing what went wrong, while the handler chooses the
status, translates the message, and gives clients the same response structure for every failure.
It is available in `com.tecknobit.equinoxbackend.environment.exceptions`

It covers two kinds of failure: the [Equinox exceptions](index.md) thrown by your code or by the
library, and the validation errors Spring raises when a request body does not satisfy its constraints.
Other exceptions keep the handling defined by Spring or by your application

## Registration

The handler is active as soon as Equinox is on the classpath of your Spring Boot application.
`EquinoxExceptionsAutoConfiguration`, included in the Equinox JAR, registers it after your
application's own beans have been defined, so no import or component scan is needed

This order lets your application take precedence. If the context already contains an
`EquinoxGlobalExceptionHandler`, or a subclass of it, the default is not created. For the same reason,
applications that register the handler through component scanning or `@Import` continue to work
without ending up with two copies

What the auto-configuration does not provide is the text of the messages. The handler looks them up in
the application's `MessageSource`, so the context also needs
[MessageSourceConfig](../Configurations.md#messagesource), which loads the bundles supplied by Equinox,
or your own message source containing the keys you use

## Equinox exceptions

An `EquinoxException` carries a message key rather than a finished sentence, together with its formatting
arguments, a locale, and an HTTP status. This lets the code that throws it stay independent of the
user's language: the handler resolves the text only when it builds the response

For example, `new EquinoxBadRequestException("wrong_email")` produces an HTTP 400 response whose body
contains the translated message

```json
{
  "status": "FAILED",
  "response": "Email is not valid"
}
```

A missing translation should not hide the original failure. If the message source reports that the key
does not exist by throwing `NoSuchMessageException`, the handler falls back to the generic
`unknown_server_error` message and keeps the status of the exception. If that message is missing too,
as in an application without the Equinox bundles, the response contains the original key

The supplied `MessageSourceConfig` behaves differently: it returns an unresolved key as the message,
so the fallback is not used. With that configuration, a key such as `item_conflict` appearing in a
response usually means that its translation is missing from the bundle

## Request validation

When a validated request body is rejected, Spring throws `MethodArgumentNotValidException` before the
controller method runs. The handler converts it into an HTTP 400 response with the same structure
used for Equinox exceptions, so clients do not need a separate case for invalid input

A request can violate several constraints at once, but the response reports only one field error. The
message declared on that constraint is treated as a message key and translated using the current locale,
which is why constraints should declare a key from your bundle instead of a literal sentence

Two cases do not follow this path. If the failure has no field message, the response uses the default
message of `EquinoxBadRequestException`. If the message source throws `NoSuchMessageException` for the
declared message, the response contains that message without translating it, so clients still receive
the reason for the failure

See the [validation guide](../Validation/index.md) for request DTO examples

## Customization

Extend the handler when your application needs a different status, message, or response body. Each of
these decisions belongs to its own protected method, so you can override one and keep the rest of the
behavior

| Method | Purpose |
| --- | --- |
| `resolveExceptionError(exception)` | Selects the HTTP response status |
| `getInternationalizedMessage(exception)` | Resolves the exception message |
| `assembleResponse(message)` | Builds the response body |

`assembleResponse(message)` is shared by both kinds of failure, so overriding it changes the validation
responses as well. The other two methods apply only to Equinox exceptions

For example, this handler returns the message in an `error` field instead of the default structure

=== "Java"

    ```java
    import com.tecknobit.equinoxbackend.environment.exceptions.EquinoxGlobalExceptionHandler;
    import org.json.JSONObject;
    import org.springframework.core.Ordered;
    import org.springframework.core.annotation.Order;
    import org.springframework.web.bind.annotation.RestControllerAdvice;

    @Order(Ordered.HIGHEST_PRECEDENCE)
    @RestControllerAdvice
    public class CustomExceptionHandler extends EquinoxGlobalExceptionHandler {

        @Override
        protected String assembleResponse(String message) {
            return new JSONObject()
                    .put("error", message)
                    .toString();
        }

    }
    ```

=== "Kotlin"

    ```kotlin
    import com.tecknobit.equinoxbackend.environment.exceptions.EquinoxGlobalExceptionHandler
    import org.json.JSONObject
    import org.springframework.core.Ordered
    import org.springframework.core.annotation.Order
    import org.springframework.web.bind.annotation.RestControllerAdvice

    @Order(Ordered.HIGHEST_PRECEDENCE)
    @RestControllerAdvice
    class CustomExceptionHandler : EquinoxGlobalExceptionHandler() {

        override fun assembleResponse(message: String): String {
            return JSONObject()
                .put("error", message)
                .toString()
        }

    }
    ```

!!! warning "Keep `@Order` when scanning Equinox packages"

    The [launch examples](../Environment.md#out-of-the-box-launch) scan `com.tecknobit.*`, which also
    registers the base handler. Both handlers can then process the same exceptions, and without an
    explicit order Spring may choose the base one, ignoring your customization

    `@Order(Ordered.HIGHEST_PRECEDENCE)` makes Spring try your handler first. If your application does
    not scan the handler package, your subclass replaces the default and the annotation is not needed
