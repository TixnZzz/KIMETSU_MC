package com.kimetsu.eternalnight.ability;

import java.util.List;

/**
 * Representation of a Breathing Style (e.g. Water Breathing).
 */
public interface BreathStyle {

    String id();

    String nameKey();

    int formCount();

    List<BreathForm> forms();

    BreathForm getForm(int formId);
}
