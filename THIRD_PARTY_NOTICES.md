# Third-party notices

The app lists every third-party component with its license text under Settings › Open-source licenses.
The list is collected at build time by the AboutLibraries Gradle plugin (`androidApp`); what it cannot find on its own
lives in `androidApp/aboutlibraries/`: the bundled fonts (SIL OFL 1.1), the Lucide icons (ISC, partly MIT), the
license corrections below, each with its full text, and the Apache License 2.0 text (the plugin runs offline, so it
does not download license texts).

## Streaming API for XML (javax.xml.stream:stax-api 1.0-2)

Offered under CDDL 1.0 or GPL 2.0 with the Classpath exception. MashMate uses it under the
Common Development and Distribution License (CDDL) 1.0 (the owner's decision). Copyright Sun Microsystems, Inc.

Source code: https://repo1.maven.org/maven2/javax/xml/stream/stax-api/1.0-2/stax-api-1.0-2-sources.jar

## Stax2 API (org.codehaus.woodstox:stax2-api)

Its POM names the BSD 2-Clause license without the text; the text with its copyright line (FasterXML.com) is added.
