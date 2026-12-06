package org.stvnadore.core.integration;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.ir.StvnValue.*;
import org.stvnadore.core.validation.CircularReferenceException;
import org.stvnadore.core.validation.MalformedPayloadException;
import org.stvnadore.core.validation.MalformedSchemaException;

import java.util.Optional;

/**
 * Verification test suite for Iteration 1: Typed Constants with Value Sigils ({@code #}).
 */
@NullMarked
public class StvnTypedConstantsTest {

  @Test
  public void testScalarConstants() {
    String payload = """
        {
          :defs {
            #MAX_RETRY :Int 3
            #APP_NAME :String "STVN Core"
            #PI :Float 3.14
            #IS_ENABLED :Boolean #TRUE
          }
          :type :Tuple( :Int :String :Float :Boolean )
          :body ( #MAX_RETRY #APP_NAME #PI #IS_ENABLED )
        }
        """;

    var irOpt = StvnCompiler.compilePayload(payload);
    Assertions.assertTrue(irOpt.isPresent());
    var ir = irOpt.get();
    Assertions.assertInstanceOf(StvnTuple.class, ir);
    var tuple = (StvnTuple) ir;
    Assertions.assertEquals(4, tuple.elements().size());
    Assertions.assertEquals(3L, ((StvnInt) tuple.elements().get(0)).value().longValue());
    Assertions.assertEquals("STVN Core", ((StvnString) tuple.elements().get(1)).value());
    Assertions.assertEquals(3.14, ((StvnFloat) tuple.elements().get(2)).decimalValue().doubleValue(), 0.001);
    Assertions.assertTrue(((StvnBoolean) tuple.elements().get(3)).value());

    // Round-trip binary encoding verification
    var encoder = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault());
    var encoded = encoder.encode(ir);
    var rootPointer = StvnBinaryDecoder.openStrict(encoded, new SchemaIdentityStrategy.UniversalDefault());
    var decodedIr = StvnBinaryDecoder.unpackIr(rootPointer, Optional.of(ir.schema()));
    Assertions.assertEquals(ir, decodedIr);
  }

  @Test
  public void testCompoundAndCollectionConstants() {
    String payload = """
        {
          :defs {
            :CoordPair :Tuple( :Float :Float )
            :PortSeq :Seq( :Int )
            #DEFAULT_COORDINATES :CoordPair ( 12.34 56.78 )
            #ALLOWED_PORTS :PortSeq [ 80 443 8080 ]
          }
          :type :Tuple( :CoordPair :PortSeq )
          :body ( #DEFAULT_COORDINATES #ALLOWED_PORTS )
        }
        """;

    var irOpt = StvnCompiler.compilePayload(payload);
    Assertions.assertTrue(irOpt.isPresent());
    var ir = irOpt.get();
    Assertions.assertInstanceOf(StvnTuple.class, ir);
  }

  @Test
  public void testConstantReferencingAnotherConstant() {
    String payload = """
        {
          :defs {
            #BASE_PORT :Int 8000
            #SERVICE_PORT :Int #BASE_PORT
          }
          :type :Int
          :body #SERVICE_PORT
        }
        """;

    var irOpt = StvnCompiler.compilePayload(payload);
    Assertions.assertTrue(irOpt.isPresent());
    var ir = irOpt.get();
    Assertions.assertInstanceOf(StvnInt.class, ir);
    Assertions.assertEquals(8000L, ((StvnInt) ir).value().longValue());
  }

  @Test
  public void testConstantWithMetadataConstraintsSuccess() {
    String payload = """
        {
          :defs {
            :HttpPort { #minIncl 1024 #maxExcl 65536 } :Int
            #HTTP_PORT :HttpPort 8080
          }
          :type :HttpPort
          :body #HTTP_PORT
        }
        """;

    var irOpt = StvnCompiler.compilePayload(payload);
    Assertions.assertTrue(irOpt.isPresent());
    Assertions.assertEquals(8080L, ((StvnInt) irOpt.get()).value().longValue());
  }

  @Test
  public void testConstantWithMetadataConstraintsOutOfBoundsFails() {
    String payload = """
        {
          :defs {
            :HttpPort { #minIncl 1024 #maxExcl 65536 } :Int
            #HTTP_PORT :HttpPort 80
          }
          :type :HttpPort
          :body #HTTP_PORT
        }
        """;

    var ex = Assertions.assertThrows(MalformedSchemaException.class, () -> StvnCompiler.compilePayload(payload));
    Assertions.assertTrue(ex.getMessage().contains("Constraint violation (:HttpPort)"));
  }

  @Test
  public void testConstantWithRegexConstraintFails() {
    String payload = """
        {
          :defs {
            :SemVerStr { #regex "^\\\\d+\\\\.\\\\d+\\\\.\\\\d+$" } :String
            #SEMVER :SemVerStr "v1.0-beta"
          }
          :type :SemVerStr
          :body #SEMVER
        }
        """;

    var ex = Assertions.assertThrows(MalformedSchemaException.class, () -> StvnCompiler.compilePayload(payload));
    Assertions.assertTrue(ex.getMessage().contains("Constraint violation (:SemVerStr)"));
  }

  @Test
  public void testCircularConstantDependencyDetected() {
    String payload = """
        {
          :defs {
            #CONST_A :Int #CONST_B
            #CONST_B :Int #CONST_A
          }
          :type :Int
          :body #CONST_A
        }
        """;

    var ex = Assertions.assertThrows(CircularReferenceException.class, () -> StvnCompiler.compilePayload(payload));
    Assertions.assertTrue(ex.getMessage().contains("Circular constant definition detected"));
  }

  @Test
  public void testDuplicateConstantDefinitionFailsZeroShadowing() {
    String payload = """
        {
          :defs {
            #MAX_LIMIT :Int 100
            #MAX_LIMIT :Int 200
          }
          :type :Int
          :body #MAX_LIMIT
        }
        """;

    var ex = Assertions.assertThrows(IllegalStateException.class, () -> StvnCompiler.compilePayload(payload));
    Assertions.assertTrue(ex.getMessage().contains("Zero-Shadowing constraint violated: #MAX_LIMIT"));
  }

  @Test
  public void testBareTypeKeywordInPayloadPositionFailsParsing() {
    String payload = """
        {
          :defs {
            :MyType :Int
          }
          :type :Int
          :body :MyType
        }
        """;

    var ex = Assertions.assertThrows(RuntimeException.class, () -> StvnCompiler.compilePayload(payload));
    Assertions.assertTrue(ex.getMessage().contains("STVN Syntax Error"));
    Assertions.assertFalse(ex.getMessage().toLowerCase().contains("mismatched input"));
  }

  @Test
  public void testLegacyConstantWithColonPrefixFailsParsing() {
    String payload = """
        {
          :defs {
            :MAX_RETRY :Int 3
          }
          :type :Int
          :body :MAX_RETRY
        }
        """;

    var ex = Assertions.assertThrows(RuntimeException.class, () -> StvnCompiler.compilePayload(payload));
    Assertions.assertTrue(ex.getMessage().contains("STVN Syntax Error"));
    Assertions.assertFalse(ex.getMessage().toLowerCase().contains("mismatched input"));
  }

  @Test
  public void testUndeclaredValueKeywordInPayloadPositionFails() {
    String payload = """
        {
          :type :Int
          :body #UNDECLARED_CONST
        }
        """;

    var ex = Assertions.assertThrows(MalformedPayloadException.class, () -> StvnCompiler.compilePayload(payload));
    Assertions.assertTrue(ex.getMessage().contains("Undeclared value keyword or constant: '#UNDECLARED_CONST'"));
  }
}
