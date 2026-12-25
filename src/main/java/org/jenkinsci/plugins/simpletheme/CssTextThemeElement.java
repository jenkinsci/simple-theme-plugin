package org.jenkinsci.plugins.simpletheme;

import hudson.Extension;
import hudson.Util;
import hudson.model.Descriptor;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.MessageFormat;
import java.util.HexFormat;
import java.util.Set;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.DataBoundSetter;
import org.kohsuke.stapler.Stapler;
import org.kohsuke.stapler.StaplerRequest2;

public class CssTextThemeElement extends ThemeElement {

    private static final String CSS_HTML = "<link type=\"text/css\" rel=\"stylesheet\" href=\"{0}\"/>";

    private String text;

    @DataBoundConstructor
    public CssTextThemeElement(String text) {
        setText(text);
    }

    public String getText() {
        return text;
    }

    @DataBoundSetter
    public void setText(String text) {
        this.text = text;
    }

    @Override
    public void collectHeaderFragment(Set<String> fragments, boolean injectCss) {
        if (!injectCss) {
            return;
        }
        String css = getText();
        if (css == null || css.isBlank()) {
            return;
        }
        fragments.add(MessageFormat.format(CSS_HTML, buildStylesheetUrl(css)));
    }

    static String buildStylesheetUrl(String css) {
        StaplerRequest2 request = Stapler.getCurrentRequest2();
        String contextPath = request != null ? Util.escape(request.getContextPath()) : "";
        return contextPath + "/" + CssTextThemeAction.URL_NAME + "/" + contentHash(css) + ".css";
    }

    static String contentHash(String css) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(css.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    @Extension
    @Symbol("cssText")
    public static final class DescriptorImpl extends Descriptor<ThemeElement> {

        @Override
        public String getDisplayName() {
            return Messages.cssText();
        }
    }
}
