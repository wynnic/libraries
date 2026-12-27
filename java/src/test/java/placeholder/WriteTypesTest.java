package placeholder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WriteTypesTest {
    @Test
    void theCommittedTypesAreWhatTheDescriptionGives() throws IOException {
        assertEquals(WriteTypes.liveTypes(), Files.readString(WriteTypes.LIVE), "Run \"./gradlew types\"");
    }

    @Test
    void valuesThatCanGrowArePlainText() {
        assertField("String kind", "{'type':'string','enum':['sell','buy']}");
    }

    @Test
    void wholeNumbersAreLargeOnesAndCanBeNullOnlyIfTheDescriptionSaysSo() {
        assertField("long kind", "{'type':'integer','maximum':9007199254740991}");
        assertField("Long kind", "{'type':['integer','null']}");
        assertField("Long kind", "{'anyOf':[{'type':'integer'},{'type':'null'}]}");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{'type':'tuple'}",
        "{'description':'Anything'}",
        "{'type':['string','integer']}",
        "{'type':'object','properties':{'inside':{'oneOf':[{'type':'string'}]}}}",
        "{'type':'object','properties':{'class':{'type':'string'}}}",
        "{'anyOf':[{'type':'string'}],'properties':{}}",
        "{'$ref':'https://example.com/schema.json'}",
    })
    void theWriterStopsAtWhatItDoesNotKnow(String schema) {
        var error = assertThrows(IllegalArgumentException.class, () -> typesWith(schema));
        assertTrue(error.getMessage().contains("Thing"), error.getMessage());
    }

    @Test
    void theWriterStopsAtTwoDifferentObjectsWithOneName() {
        var schemas = json("""
            {'AdvertItem':{'type':'object','properties':{'id':{'type':'string'}}},
             'Advert':{'type':'object','properties':{'item':{'type':'object','properties':{'name':{'type':'string'}}}}}}""");
        assertThrows(IllegalArgumentException.class, () -> WriteTypes.typesOf(describing(schemas), new JsonObject()));
    }

    @Test
    void theWriterStopsAtAnAnswerWithoutAName() {
        var description = json("""
            {'components':{'schemas':{}},'paths':{'/new/v1':{'get':{'operationId':'getNew','responses':{'200':
             {'content':{'application/json':{'schema':{'type':'object','properties':{}}}}}}}}}}""");
        var error = assertThrows(IllegalArgumentException.class, () -> WriteTypes.typesOf(description, new JsonObject()));
        assertTrue(error.getMessage().contains("getNew"));
    }

    private static void assertField(String expected, String schema) {
        var types = typesWith(schema);
        assertTrue(types.contains(expected), types);
    }

    private static String typesWith(String kind) {
        var schemas = json("{'Thing':{'type':'object','properties':{'kind':" + kind + "},'required':['kind']}}");
        return WriteTypes.typesOf(describing(schemas), new JsonObject());
    }

    private static JsonObject describing(JsonObject schemas) {
        var description = json("{'paths':{},'components':{}}");
        description.getAsJsonObject("components").add("schemas", schemas);
        return description;
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
    }
}
