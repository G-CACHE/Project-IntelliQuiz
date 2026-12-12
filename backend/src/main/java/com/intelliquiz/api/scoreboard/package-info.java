@org.springframework.modulith.ApplicationModule(
    allowedDependencies = {"shared", "quiz", "team", "team :: events", "submission", "submission :: events"}
)
package com.intelliquiz.api.scoreboard;
