package com.smartfnb.pos.common.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the single-page app. Forwards client-side routes (any single path segment without a
 * dot, e.g. {@code /menu}, {@code /checkout}) to {@code index.html} so deep links / refreshes
 * work. Static assets (paths containing a dot) and {@code /api/**} are unaffected.
 */
@Controller
public class SpaForwardController {

  @GetMapping(value = {"/", "/{path:[^\\.]*}"})
  public String forward() {
    return "forward:/index.html";
  }
}
