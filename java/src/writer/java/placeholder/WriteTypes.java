package placeholder;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import javax.lang.model.SourceVersion;

/** Writes one record for each object in the API's description, and for each answer. */
final class WriteTypes {
    static final Path LIVE = Path.of("src/main/java/placeholder/Live.java");
    private static final Path DESCRIPTIONS = Path.of("../descriptions");
    private static final String REFERENCE = "#/components/schemas/";

    /** These say more about a value, but don't change its type. */
    private static final Set<String> REMARKS =
            Set.of("description", "example", "default", "format", "pattern", "minLength", "minimum", "maximum", "exclusiveMinimum");

    /**
     * An object inside another one has no name in the description. It gets that of the outer one with that of its field, without the "s" of a list:
     * `Month.files` has the type `MonthFile`. These are the exceptions. Two objects can only share a name if they are the same.
     */
    private static final Map<String, String> INNER_NAMES = Map.ofEntries(
            Map.entry("TerritoryLocation.start", "Corner"),
            Map.entry("TerritoryLocation.end", "Corner"),
            Map.entry("TerritoryChangePage.recorded", "Period"),
            Map.entry("WorldHourPage.recorded", "Period"),
            Map.entry("GuildWithNames.names", "GuildName"),
            Map.entry("GuildDay.raidTotals", "TotalsByRaid"),
            Map.entry("GuildTotals.raidTotals", "TotalsByRaid"),
            Map.entry("GuildDay.raidsReadAt", "TimesByRaid"),
            Map.entry("AllGuildsDay.raidsReadAt", "TimesByRaid"),
            Map.entry("AdvertWithPlayer.item", "AdvertItem"),
            Map.entry("AdvertWithPlayer.rolls", "AdvertRoll"),
            Map.entry("AdvertWithPlayer.player", "AdvertPlayer"));

    private final Map<String, String> records = new LinkedHashMap<>();

    private WriteTypes() {}

    public static void main(String[] arguments) throws IOException {
        Files.writeString(LIVE, liveTypes());
    }

    static String liveTypes() throws IOException {
        return typesOf(read("api.json"), read("answer-names.json"));
    }

    private static JsonObject read(String file) throws IOException {
        return JsonParser.parseString(Files.readString(DESCRIPTIONS.resolve(file))).getAsJsonObject();
    }

    /** `answerNames` names the answers that the description doesn't. */
    static String typesOf(JsonObject description, JsonObject answerNames) {
        var types = new LinkedHashMap<String, JsonObject>();
        description.getAsJsonObject("components").getAsJsonObject("schemas").asMap().forEach((name, schema) -> types.put(name, schema.getAsJsonObject()));
        for (var path : description.getAsJsonObject("paths").asMap().values()) {
            for (var operation : path.getAsJsonObject().asMap().values()) {
                var answer = answerOf(operation.getAsJsonObject());
                if (answer == null || answer.has("$ref")) continue;
                var id = operation.getAsJsonObject().get("operationId").getAsString();
                if (!answerNames.has(id)) throw new IllegalArgumentException("The answer of " + id + " has no name");
                var name = answerNames.get(id).getAsString();
                if (types.put(name, answer) != null) throw new IllegalArgumentException("Two types are called " + name);
            }
        }

        var writer = new WriteTypes();
        types.forEach((name, schema) -> writer.typeOf(schema, name, name));
        return """
                package placeholder;

                import java.util.List;
                import java.util.Map;

                // Written by "./gradlew types" from descriptions/api.json. Don't change it by hand.

                /**
                 * What the API answers. Times and days are text, as the API writes them. What can be missing is null.
                 * A new field can come with any version, so read these records, but don't make or take apart your own.
                 */
                public final class Live {
                    private Live() {}

                %s}
                """.formatted(String.join("\n", writer.records.values()));
    }

    private static JsonObject answerOf(JsonObject operation) {
        var good = operation.getAsJsonObject("responses").getAsJsonObject("200");
        var content = good == null ? null : good.getAsJsonObject("content");
        var json = content == null ? null : content.getAsJsonObject("application/json");
        return json == null ? null : json.getAsJsonObject("schema");
    }

    /** `where` is for the message when we have to stop, `name` for an object that has no name yet. */
    private String typeOf(JsonObject schema, String where, String name) {
        if (schema.has("$ref")) {
            allowOnly(schema, where, "$ref");
            var reference = schema.get("$ref").getAsString();
            if (!reference.startsWith(REFERENCE)) throw new IllegalArgumentException(where + ": unknown reference " + reference);
            return reference.substring(REFERENCE.length());
        }
        if (schema.has("anyOf")) {
            allowOnly(schema, where, "anyOf");
            var options = new ArrayList<JsonObject>();
            schema.getAsJsonArray("anyOf").forEach((option) -> options.add(option.getAsJsonObject()));
            return typeOrNull(options, where, name);
        }
        if (schema.has("type") && schema.get("type").isJsonArray()) {
            var options = new ArrayList<JsonObject>();
            for (var type : schema.getAsJsonArray("type")) {
                var option = schema.deepCopy();
                option.add("type", type);
                options.add(option);
            }
            return typeOrNull(options, where, name);
        }

        switch (schema.has("type") ? schema.get("type").getAsString() : "") {
            case "string":
                // New values can appear at any time, so a list of them stays plain text.
                allowOnly(schema, where, "type", "enum");
                return "String";
            case "integer":
                allowOnly(schema, where, "type");
                return "long";
            case "number":
                allowOnly(schema, where, "type");
                return "double";
            case "boolean":
                allowOnly(schema, where, "type");
                return "boolean";
            case "array":
                allowOnly(schema, where, "type", "items");
                return "List<" + boxed(typeOf(schema.getAsJsonObject("items"), where, name.replaceFirst("s$", ""))) + ">";
            case "object":
                if (schema.has("properties")) return writeRecord(schema, where, name);
                allowOnly(schema, where, "type", "additionalProperties", "propertyNames");
                if (!schema.has("additionalProperties")) throw new IllegalArgumentException(where + ": nothing says what is in this object");
                return "Map<String, " + boxed(typeOf(schema.getAsJsonObject("additionalProperties"), where, name)) + ">";
            default:
                throw new IllegalArgumentException(where + ": unknown kind of schema " + schema);
        }
    }

    private String typeOrNull(List<JsonObject> options, String where, String name) {
        var others = options.stream().filter((option) -> !isNull(option)).toList();
        if (others.size() != 1) throw new IllegalArgumentException(where + ": Java has no type for one of several");
        var type = typeOf(others.get(0), where, name);
        return others.size() < options.size() ? boxed(type) : type;
    }

    private static boolean isNull(JsonObject schema) {
        return schema.has("type") && schema.get("type").isJsonPrimitive() && schema.get("type").getAsString().equals("null");
    }

    private static boolean canBeNull(JsonObject schema) {
        if (schema.has("anyOf")) return schema.getAsJsonArray("anyOf").asList().stream().anyMatch((option) -> isNull(option.getAsJsonObject()));
        return schema.has("type") && schema.get("type").isJsonArray() && schema.getAsJsonArray("type").contains(new JsonPrimitive("null"));
    }

    private static String boxed(String type) {
        return switch (type) {
            case "long" -> "Long";
            case "double" -> "Double";
            case "boolean" -> "Boolean";
            default -> type;
        };
    }

    private String writeRecord(JsonObject schema, String where, String name) {
        allowOnly(schema, where, "type", "properties", "required");
        records.putIfAbsent(name, "");
        var required = new TreeSet<String>();
        if (schema.has("required")) schema.getAsJsonArray("required").forEach((field) -> required.add(field.getAsString()));

        var explained = new ArrayList<String>();
        var fields = new ArrayList<String>();
        schema.getAsJsonObject("properties").asMap().forEach((field, value) -> {
            var place = name + "." + field;
            if (!SourceVersion.isName(field)) throw new IllegalArgumentException(place + ": Java doesn't allow this name");
            var inner = INNER_NAMES.getOrDefault(place, name + field.substring(0, 1).toUpperCase() + field.substring(1));
            var type = typeOf(value.getAsJsonObject(), place, inner);
            fields.add("            " + (required.contains(field) ? type : boxed(type)) + " " + field);
            var text = explanationOf(value.getAsJsonObject());
            if ((!required.contains(field) || canBeNull(value.getAsJsonObject())) && !text.toLowerCase().contains("null")) text = (text + " Can be null.").trim();
            if (!text.isEmpty()) explained.add("     * @param " + field + " " + text + "\n");
        });

        var comment = explained.isEmpty() ? "" : "    /**\n" + String.join("", explained) + "     */\n";
        var written = comment + "    public record " + name + "(\n" + String.join(",\n", fields) + ") {}\n";
        var before = records.put(name, written);
        if (!"".equals(before) && !written.equals(before)) throw new IllegalArgumentException(where + ": two different objects are called " + name);
        return name;
    }

    /** The explanation can also be at one of the options, as it is for `Territory.exact`. */
    private static String explanationOf(JsonObject schema) {
        var places = new ArrayList<JsonElement>(List.of(schema));
        if (schema.has("anyOf")) schema.getAsJsonArray("anyOf").forEach(places::add);
        return places.stream()
                .map((place) -> place.getAsJsonObject().get("description"))
                .filter((text) -> text != null)
                .map((text) -> text.getAsString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("*/", "*&#47;")
                        .replaceAll("`([^`]*)`", "{@code $1}").replace("\n", "\n     * "))
                .findFirst().orElse("");
    }

    private static void allowOnly(JsonObject schema, String where, String... keywords) {
        var unknown = schema.keySet().stream()
                .filter((keyword) -> !Set.of(keywords).contains(keyword) && !REMARKS.contains(keyword))
                .collect(Collectors.joining(", "));
        if (!unknown.isEmpty()) throw new IllegalArgumentException(where + ": this writer doesn't know " + unknown + " here");
    }
}
