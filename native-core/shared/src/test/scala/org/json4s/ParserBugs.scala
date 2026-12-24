package org.json4s

import org.scalatest.wordspec.AnyWordSpec
import util.control.Exception.*

class ParserBugs extends AnyWordSpec {
  import native.JsonMethods.*
  import native.JsonParser

  "For ParserBugs" should {
    "Unicode ffff is a valid char in string literal" in {
      assert(parseOpt("{\"x\":\"\uffff\"} ").isDefined)
    }

    "Does not hang when parsing 2.2250738585072012e-308" in {
      assert(allCatch.opt(parse(""" [ 2.2250738585072012e-308 ] """)).isEmpty)
      assert(allCatch.opt(parse(""" [ 22.250738585072012e-309 ] """)).isEmpty)
    }

    "Does not allow colon at start of array (1039)" in {
      assert(parseOpt("""[:"foo", "bar"]""").isEmpty)
    }

    "Does not allow colon instead of comma in array (1039)" in {
      assert(parseOpt("""["foo" : "bar"]""").isEmpty)
    }

    "Does not allow a missing comma between values (497)" in {
      assert(parseOpt("""{"foo":[{"bar":1},{"bar":2}{"bar":3}]}""").isEmpty)
      assert(parseOpt("""[1 2]""").isEmpty)
      assert(parseOpt("""["a" "b"]""").isEmpty)
      assert(parseOpt("""[[1] [2]]""").isEmpty)
      assert(parseOpt("""{"a":1 "b":2}""").isEmpty)
      assert(parseOpt("""{"a":{} "b":2}""").isEmpty)
    }

    "Does not allow extra commas (492)" in {
      assert(parseOpt("""[1,,2]""").isEmpty)
      assert(parseOpt("""[,1]""").isEmpty)
      assert(parseOpt("""[1,]""").isEmpty)
      assert(parseOpt("""[,]""").isEmpty)
      assert(parseOpt("""{"a":1,,"b":2}""").isEmpty)
      assert(parseOpt("""{,"a":1}""").isEmpty)
      assert(parseOpt("""{"a":1,}""").isEmpty)
      assert(parseOpt("""{"a",:1}""").isEmpty)
      assert(parseOpt("""{"a":,1}""").isEmpty)
    }

    "Parses commas between values" in {
      assert(parse("""[1, 2 ,3]""") == JArray(List(JInt(1), JInt(2), JInt(3))))
      assert(parse("""[ [] , {} ]""") == JArray(List(JArray(Nil), JObject())))
      assert(
        parse("""{"a":[1,{"b":null}],"c":true}""") == JObject(
          "a" -> JArray(List(JInt(1), JObject("b" -> JNull))),
          "c" -> JBool(true)
        )
      )
    }

    "Solo quote mark should fail cleanly (not StringIndexOutOfBoundsException) (1041)" in {
      try {
        JsonParser.parse("\"", discardParser)
        fail("should be throw ParseException")
      } catch {
        case e: ParserUtil.ParseException =>
          assert(e.getMessage.startsWith("unexpected eof"))
      }
    }

    "Field names must be quoted" in {
      val json = JObject(List(JField("foo\nbar", JInt(1))))
      val s = compact(render(json))
      assert(s == """{"foo\nbar":1}""")
      assert(parse(s) == json)
    }
  }

  private[this] val discardParser = (p: JsonParser.Parser) => {
    var token: JsonParser.Token = p.nextToken
    while (token != JsonParser.End) {
      token = p.nextToken
    }
  }
}
