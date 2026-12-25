package org.jenkinsci.plugins.simpletheme;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.net.URL;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import jenkins.model.Jenkins;
import org.codefirst.SimpleThemeDecorator;
import org.htmlunit.WebResponse;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.MockAuthorizationStrategy;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class CssTextThemeActionTest {

    @Test
    void servesCssTextOverUnprotectedRootActionAndUpdatesWithConfig(JenkinsRule j) throws Exception {
        j.jenkins.setSecurityRealm(j.createDummySecurityRealm());
        j.jenkins.setAuthorizationStrategy(new MockAuthorizationStrategy()
                .grant(Jenkins.ADMINISTER)
                .everywhere()
                .to("admin"));

        SimpleThemeDecorator decorator = j.jenkins.getDescriptorByType(SimpleThemeDecorator.class);
        String initialCss = ".custom-banner { color: green; }";
        decorator.setElements(List.of(new CssTextThemeElement(initialCss)));
        decorator.save();

        String href;
        try (JenkinsRule.WebClient adminClient = j.createWebClient().login("admin")) {
            HtmlPage homePage = adminClient.goTo("");
            HtmlElement link = homePage.getFirstByXPath(
                    "//link[@type='text/css' and @rel='stylesheet' and contains(@href,'simple-theme-css/')]");
            assertNotNull(link);
            assertThat(homePage.getByXPath("//style[contains(text(),'custom-banner')]"), is(empty()));
            href = link.getAttribute("href");
        }

        URL cssUrl = j.getURL().toURI().resolve(href).toURL();
        try (JenkinsRule.WebClient anonClient = j.createWebClient()) {
            WebResponse cssResponse = anonClient.getPage(cssUrl).getWebResponse();
            assertEquals(200, cssResponse.getStatusCode());
            assertThat(cssResponse.getContentType(), containsString("text/css"));
            assertEquals("nosniff", cssResponse.getResponseHeaderValue("X-Content-Type-Options"));
            assertThat(cssResponse.getContentAsString(), is(initialCss));

            decorator.setElements(List.of(new CssTextThemeElement(".updated-banner { color: blue; }")));
            decorator.save();
        }

        try (JenkinsRule.WebClient freshClient = j.createWebClient()) {
            freshClient.getOptions().setThrowExceptionOnFailingStatusCode(false);
            WebResponse oldResponse = freshClient.getPage(cssUrl).getWebResponse();
            assertEquals(404, oldResponse.getStatusCode());
        }
    }

    @Test
    void skipsBlankCssAndRespectsInjectCssFlag(JenkinsRule j) {
        CssTextThemeElement blankElement = new CssTextThemeElement("   ");
        Set<String> fragments = new LinkedHashSet<>();
        blankElement.collectHeaderFragment(fragments, true);
        assertThat(fragments, is(empty()));

        CssTextThemeElement validElement = new CssTextThemeElement("body { color: black; }");
        validElement.collectHeaderFragment(fragments, false);
        assertThat(fragments, is(empty()));

        validElement.collectHeaderFragment(fragments, true);
        assertThat(fragments, is(not(empty())));
    }

    @Test
    void rejectsUnknownOrMalformedPathsWithNotFound(JenkinsRule j) throws Exception {
        SimpleThemeDecorator decorator = j.jenkins.getDescriptorByType(SimpleThemeDecorator.class);
        decorator.setElements(List.of(new CssTextThemeElement("body { color: red; }")));
        decorator.save();

        try (JenkinsRule.WebClient webClient = j.createWebClient()) {
            webClient.getOptions().setThrowExceptionOnFailingStatusCode(false);
            WebResponse badHash = webClient
                    .getPage(j.getURL()
                            .toURI()
                            .resolve("simple-theme-css/nonexistent.css")
                            .toURL())
                    .getWebResponse();
            assertEquals(404, badHash.getStatusCode());

            WebResponse noSuffix = webClient
                    .getPage(j.getURL().toURI().resolve("simple-theme-css/abc").toURL())
                    .getWebResponse();
            assertEquals(404, noSuffix.getStatusCode());
        }
    }
}
