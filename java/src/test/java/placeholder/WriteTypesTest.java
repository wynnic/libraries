package placeholder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WriteTypesTest {
    @Test
    void theCommittedTypesAreWhatTheDescriptionGives() throws IOException {
        assertEquals(WriteTypes.liveTypes(), Files.readString(WriteTypes.LIVE), "Run \"./gradlew types\"");
        assertEquals(WriteTypes.dataTypes(), Files.readString(WriteTypes.DATA), "Run \"./gradlew types\"");
    }

    @Test
    void valuesThatCanGrowArePlainText() {
        assertField("String kind", "{'type':'string','enum':['sell','buy'],'x-extensible-enum':true}");
        assertField("String kind", "{'type':['string','null'],'enum':['sell',null],'x-extensible-enum':true}");
    }

    @Test
    void wholeNumbersAreLargeOnesAndCanBeNullOnlyIfTheDescriptionSaysSo() {
        assertField("long kind", "{'type':'integer','maximum':9007199254740991}");
        assertField("Long kind", "{'type':['integer','null']}");
        assertField("Long kind", "{'anyOf':[{'type':'integer'},{'type':'null'}]}");
    }

    @Test
    void aValueOfSeveralTypesIsAnObjectOnlyInDataFiles() {
        for (var schema : List.of("{'type':['string','number']}", "{'description':'Anything'}", "{'anyOf':[{'type':'string'},{'type':'object','properties':{}}]}")) {
            assertTrue(typesWith(schema, true).contains("Object kind"));
            assertThrows(IllegalArgumentException.class, () -> typesWith(schema, false));
        }
    }

    @Test
    void aReservedWordHasAnotherNameInCode() {
        var types = WriteTypes.typesOf(describing(json("{'Thing':{'type':'object','properties':{'class':{'type':'string','description':'Such as mage.'}}}}")), false);
        assertTrue(types.contains("@SerializedName(\"class\") String playerClass"), types);
        assertTrue(types.contains("@param playerClass Such as mage."), types);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{'type':'tuple'}",
        "{'description':'Anything'}",
        "{'type':['string','integer']}",
        "{'oneOf':[{'type':'string'}]}",
        "{'type':'object','properties':{'id':{'type':'string'}}}",
        "{'anyOf':[{'type':'string'}],'properties':{}}",
        "{'$ref':'https://example.com/schema.json'}",
    })
    void theWriterStopsAtWhatItDoesNotKnow(String schema) {
        var error = assertThrows(IllegalArgumentException.class, () -> typesWith(schema, false));
        assertTrue(error.getMessage().contains("Thing"), error.getMessage());
    }

    @Test
    void theWriterStopsAtANameThatJavaDoesNotAllow() {
        var schemas = json("{'Thing':{'type':'object','properties':{'switch':{'type':'string'}}}}");
        var error = assertThrows(IllegalArgumentException.class, () -> WriteTypes.typesOf(describing(schemas), false));
        assertTrue(error.getMessage().contains("Thing.switch"), error.getMessage());
    }

    @Test
    void theWriterStopsAtAnAnswerWithoutAName() {
        var description = json("""
            {'components':{'schemas':{}},'paths':{'/new/v1':{'get':{'operationId':'getNew','responses':{'200':
             {'content':{'application/json':{'schema':{'type':'object','properties':{}}}}}}}}}}""");
        var error = assertThrows(IllegalArgumentException.class, () -> WriteTypes.typesOf(description, false));
        assertTrue(error.getMessage().contains("getNew"));
    }

    private static void assertField(String expected, String schema) {
        var types = typesWith(schema, false);
        assertTrue(types.contains(expected), types);
    }

    private static String typesWith(String kind, boolean anyValues) {
        var schemas = json("{'Thing':{'type':'object','properties':{'kind':" + kind + "},'required':['kind']}}");
        return WriteTypes.typesOf(describing(schemas), anyValues);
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
