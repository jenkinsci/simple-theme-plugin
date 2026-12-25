package org.jenkinsci.plugins.simpletheme;

import hudson.Extension;
import hudson.ExtensionList;
import hudson.model.UnprotectedRootAction;
import hudson.util.HttpResponses;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Locale;
import org.codefirst.SimpleThemeDecorator;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;
import org.kohsuke.stapler.HttpResponse;
import org.kohsuke.stapler.StaplerRequest2;
import org.kohsuke.stapler.StaplerResponse2;
import org.kohsuke.stapler.verb.GET;

/**
 * Serves configured {@link CssTextThemeElement} rules as external stylesheets for strict CSP compatibility.
 */
@Extension
@Restricted(NoExternalUse.class)
public class CssTextThemeAction implements UnprotectedRootAction {

    static final String URL_NAME = "simple-theme-css";

    @Override
    public String getIconFileName() {
        return null;
    }

    @Override
    public String getDisplayName() {
        return null;
    }

    @Override
    public String getUrlName() {
        return URL_NAME;
    }

    @GET
    public HttpResponse doDynamic(StaplerRequest2 req) {
        String restOfPath = req.getRestOfPath();
        if (restOfPath == null || !restOfPath.startsWith("/") || !restOfPath.endsWith(".css")) {
            return HttpResponses.notFound();
        }
        String hash = restOfPath.substring(1, restOfPath.length() - 4).toLowerCase(Locale.ROOT);
        if (hash.length() != 64) {
            return HttpResponses.notFound();
        }

        SimpleThemeDecorator decorator = ExtensionList.lookupSingleton(SimpleThemeDecorator.class);
        for (ThemeElement element : decorator.getElements()) {
            if (element instanceof CssTextThemeElement cssElement) {
                String text = cssElement.getText();
                if (text != null
                        && !text.isBlank()
                        && CssTextThemeElement.contentHash(text).equals(hash)) {
                    return new HttpResponse() {
                        @Override
                        public void generateResponse(StaplerRequest2 request, StaplerResponse2 response, Object node)
                                throws IOException {
                            response.setContentType("text/css; charset=UTF-8");
                            response.setHeader("X-Content-Type-Options", "nosniff");
                            response.setHeader("Cache-Control", "public, max-age=31536000, immutable");
                            PrintWriter writer = response.getWriter();
                            writer.write(text);
                            writer.flush();
                        }
                    };
                }
            }
        }
        return HttpResponses.notFound();
    }
}
