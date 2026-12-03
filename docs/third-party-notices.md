# Third-party notices

Some licenses require the app to ship a notice and the license text with every copy (LGPL, MPL, an
Apache `NOTICE` file). No app the project ships carries such a library today.

[JLayer](http://www.javazoom.net/javalayer/javalayer.html) (`javazoom:jlayer`, LGPL 2.1) decodes
chapter listening MP3s on the JVM target, which only runs the tests and `agent-cli` and is never
distributed, so it needs no notice. Android, iOS, macOS and the web don't use it.

When a library with such a license reaches an app that ships, that app must carry its notice, the
verbatim license text and, for an LGPL library, its source or a written offer, in every copy: add
them to the app's bundle and update this page with where they live. LGPL libraries must also stay
replaceable: ship them unmodified as their own library, never shaded or merged into another one.
