package com.cobbleraids.raid;

import com.cobbleraids.RaidLog;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Finds a public method of an optional partner mod. A class that is not there is normal and says nothing: the mod is not installed. A class
 * without the method is a jar older than this one expects, and is logged once with the mod's and the method's name.
 */
public final class PartnerMethod {
    private static final Set<String> SAID = ConcurrentHashMap.newKeySet();

    private PartnerMethod() {}

    /** The method, or null when it cannot be used. */
    public static Method find(String mod, String type, String name, Class<?>... parameters) {
        return find(RaidLog::warn, mod, type, name, parameters);
    }

    static Method find(Consumer<String> log, String mod, String type, String name, Class<?>... parameters) {
        try {
            return Class.forName(type).getMethod(name, parameters);
        } catch (ClassNotFoundException absent) {
            return null;
        } catch (ReflectiveOperationException | LinkageError ex) {
            String method = type.substring(type.lastIndexOf('.') + 1) + "." + name;
            if (SAID.add(type + "." + name + java.util.Arrays.toString(parameters))) {
                log.accept(mod + " is installed but " + method + " with " + parameters.length
                        + " parameter(s) cannot be used, so what needs it stays off. Is its jar older than this one? " + ex);
            }
            return null;
        }
    }
}
