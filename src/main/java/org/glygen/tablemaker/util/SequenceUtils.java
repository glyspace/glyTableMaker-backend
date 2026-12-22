package org.glygen.tablemaker.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eurocarbdb.MolecularFramework.io.SugarImporterException;
import org.eurocarbdb.MolecularFramework.io.GlycoCT.SugarImporterGlycoCTCondensed;
import org.eurocarbdb.MolecularFramework.sugar.Anomer;
import org.eurocarbdb.MolecularFramework.sugar.GlycoNode;
import org.eurocarbdb.MolecularFramework.sugar.GlycoconjugateException;
import org.eurocarbdb.MolecularFramework.sugar.Monosaccharide;
import org.eurocarbdb.MolecularFramework.sugar.Sugar;
import org.eurocarbdb.MolecularFramework.util.visitor.GlycoVisitorException;
import org.eurocarbdb.application.glycanbuilder.ResidueType;
import org.eurocarbdb.application.glycanbuilder.dataset.ResidueDictionary;
import org.eurocarbdb.application.glycanbuilder.massutil.IonCloud;
import org.eurocarbdb.application.glycanbuilder.massutil.MassOptions;
import org.glycoinfo.GlycanCompositionConverter.conversion.CompositionConverter;
import org.glycoinfo.GlycanCompositionConverter.conversion.ConversionException;
import org.glycoinfo.GlycanCompositionConverter.structure.Composition;
import org.glycoinfo.GlycanCompositionConverter.utils.CompositionParseException;
import org.glycoinfo.GlycanCompositionConverter.utils.CompositionUtils;
import org.glycoinfo.GlycanCompositionConverter.utils.DictionaryException;
import org.glycoinfo.GlycanFormatconverter.util.exchange.SugarToWURCSGraph.SugarToWURCSGraph;
import org.glycoinfo.WURCSFramework.io.GlycoCT.GlycoVisitorValidationForWURCS;
import org.glycoinfo.WURCSFramework.io.GlycoCT.WURCSExporterGlycoCT;
import org.glycoinfo.WURCSFramework.util.WURCSException;
import org.glycoinfo.WURCSFramework.util.WURCSFactory;
import org.glycoinfo.WURCSFramework.util.exchange.WURCSExchangeException;
import org.glycoinfo.WURCSFramework.util.subsumption.WURCSSubsumptionConverter;
import org.glycoinfo.WURCSFramework.util.validation.WURCSValidator;
import org.glycoinfo.WURCSFramework.wurcs.array.LIN;
import org.glycoinfo.WURCSFramework.wurcs.array.MS;
import org.glycoinfo.WURCSFramework.wurcs.array.RES;
import org.glycoinfo.WURCSFramework.wurcs.array.UniqueRES;
import org.glycoinfo.WURCSFramework.wurcs.array.WURCSArray;
import org.glycoinfo.application.glycanbuilder.converterWURCS2.WURCS2Parser;
import org.glygen.tablemaker.exception.DataNotFoundException;
import org.glygen.tablemaker.exception.GlytoucanAPIFailedException;
import org.glygen.tablemaker.exception.GlytoucanFailedException;
import org.glygen.tablemaker.persistence.glycan.CompositionFormatDescriptor;
import org.glygen.tablemaker.persistence.glycan.CompositionType;
import org.glygen.tablemaker.persistence.glycan.Glycan;
import org.glygen.tablemaker.persistence.glycan.GlycanCodeFormatDescriptor;
import org.glygen.tablemaker.persistence.glycan.RegistrationStatus;
import org.glyspace.glytablemaker.composition.CompositionFormat;
import org.glyspace.glytablemaker.composition.CompositionParser;
import org.glyspace.glytablemaker.composition.GlycanCodeFormat;
import org.glyspace.glytablemaker.composition.GlycanCodeParser;
import org.grits.toolbox.util.structure.glycan.count.GlycanCompositionCountOperator;
import org.grits.toolbox.util.structure.glycan.count.SearchQueryItem;
import org.grits.toolbox.util.structure.glycan.filter.GlycanFilterException;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public class SequenceUtils {
	static org.slf4j.Logger logger = LoggerFactory.getLogger(SequenceUtils.class);
	
	static Map<String, String> singleLetterMapping = new HashMap<>();
	static Map<String, String> glycoGeniusMapping = new HashMap<>();
	static Map<String, String> singleLetterExportMapping = new HashMap<>();
	static List<SearchQueryItem> queryList = new ArrayList<>();	
	static Map<String, String> byonicMapping = new HashMap<>();
	
	static ObjectMapper objectMapper = new ObjectMapper();
	
	static {
		// values should match WURCS composition list here: https://gitlab.com/glycoinfo/glycompconverter
		singleLetterMapping.put("p", "P");
		singleLetterMapping.put("P", "Pen");
		singleLetterMapping.put("F", "Fuc");
		singleLetterMapping.put("H", "Hex");
		singleLetterMapping.put("A", "HexA");
		singleLetterMapping.put("N", "HexNAc");
		singleLetterMapping.put("G", "Neu5Gc");
		singleLetterMapping.put("S", "Neu5Ac");
		singleLetterMapping.put("K", "Kdn");
		singleLetterMapping.put("Sl", "NeuAcLac");
		singleLetterMapping.put("s", "S");
		
		/*singleLetterMapping.put("Sa", "Fuc");
		singleLetterMapping.put("Sm", "Fuc");
		singleLetterMapping.put("Ga", "Fuc");
		singleLetterMapping.put("Sd", "Fuc");
		singleLetterMapping.put("Se", "Fuc");
		singleLetterMapping.put("Gd", "Fuc");
		singleLetterMapping.put("Ge", "Fuc");
		singleLetterMapping.put("HexAe", "Fuc");*/
		
		glycoGeniusMapping.put("p", "P");
		glycoGeniusMapping.put("s", "S");
		glycoGeniusMapping.put("H", "Hex");
		glycoGeniusMapping.put("HN", "HexN");
		glycoGeniusMapping.put("N", "HexNAc");
		glycoGeniusMapping.put("F", "Fuc");
		glycoGeniusMapping.put("S", "Neu5Ac");
		glycoGeniusMapping.put("G", "Neu5Gc");
		glycoGeniusMapping.put("X", "Xyl");
		glycoGeniusMapping.put("UA", "HexA");
		
		
		// keys should match the the byonic queryList below, values should match the singleLetterMapping above
		singleLetterExportMapping.put("Pent", "P");
		singleLetterExportMapping.put("Fuc", "F");
		singleLetterExportMapping.put("dHex", "F");
		singleLetterExportMapping.put("Hex", "H");
		singleLetterExportMapping.put("HexA", "A");
		singleLetterExportMapping.put("HexNAc", "N");
		singleLetterExportMapping.put("NeuAc", "S");
		singleLetterExportMapping.put("NeuGc", "G");
		singleLetterExportMapping.put("Kdn", "K");
		singleLetterExportMapping.put("Me", "m");
		singleLetterExportMapping.put("Acetyl", "a");
		singleLetterExportMapping.put("Phospo", "p");
		singleLetterExportMapping.put("Sulfo", "s");
		
		// byonic to WURCS composition mapping, only differences are listed here
		byonicMapping.put("Pent", "Pen");
		byonicMapping.put("NeuAc", "Neu5Ac");
		byonicMapping.put("NeuGc", "Neu5Gc");
		byonicMapping.put("Acetyl", "Ac");
		byonicMapping.put("DiNAcBac", "Bac");
		byonicMapping.put("Phospo", "P");
		byonicMapping.put("Sulfo", "S");
		
		queryList.add(new SearchQueryItem("HexNAc", "RES\n"
				+ "1b:x-HEX-1:5\n"
				+ "2s:n-acetyl\n"
				+ "LIN\n"
				+ "1:1d(2+1)2n"));
		queryList.add(new SearchQueryItem("HexN", "RES\n"
				+ "1b:x-HEX-x:x|1:a\n"
				+ "2s:amino\n"
				+ "LIN\n"
				+ "1:1d(2+1)2n"));
		queryList.add(new SearchQueryItem("NeuAc", "RES\n"
				+ "1b:x-dgro-dgal-NON-x:x|1:a|2:keto|3:d\n"
				+ "2s:n-acetyl\n"
				+ "LIN\n"
				+ "1:1d(5+1)2n"));
		queryList.add(new SearchQueryItem("NeuGc", "RES\n"
				+ "1b:x-dgro-dgal-NON-x:x|1:a|2:keto|3:d\n"
				+ "2s:n-glycolyl\n"
				+ "LIN\n"
				+ "1:1d(5+1)2n"));
		queryList.add(new SearchQueryItem("Kdn", "RES\n"
				+ "1b:x-dgro-dgal-NON-x:x|1:a|2:keto|3:d"));
		queryList.add(new SearchQueryItem("dHex", "RES\n"
				+ "1b:x-HEX-x:x|6:d"));
		queryList.add(new SearchQueryItem("Hex", "RES\n"
				+ "1b:x-HEX-x:x"));
		queryList.add(new SearchQueryItem("Pent", "RES\n"
				+ "1b:x-PEN-x:x"));
		queryList.add(new SearchQueryItem("Me", "RES\n1s:methyl"));
		queryList.add(new SearchQueryItem("HexA", "RES\n" 
                +  "1b:x-HEX-x:x|6:a"));
		queryList.add(new SearchQueryItem("GlcA", "RES\n" 
                   +  "1b:x-dglc-HEX-1:5|6:a"));	
	    queryList.add(new SearchQueryItem("IdoA", "RES\n1b:x-lido-HEX-1:5|6:a"));
		queryList.add(new SearchQueryItem("Phospho", "RES\n1s:phosphate"));
		queryList.add(new SearchQueryItem("Sulfo", "RES\n1s:sulfate"));
		queryList.add(new SearchQueryItem("Acetyl", "RES\n1s:n-acetyl"));
	}
	
/*	
	Ethyl esterified Hexuronic acid	HexAe
	lactonized n-acetylneuraminic acid	Sl
	ammonia amidated n-acetylneuraminic acid	Sa
	methyl esterified n-acetylneuraminic acid	Sm
	ammonia amidated n-glycolylneuraminic acid	Ga
	dimethylamidated n-acetylneuraminic acid	Sd
	ethyl esterified n-acetylneuraminic acid	Se
	dimethylamidated n-glycolylneuraminic acid	Gd
	ethyl esterified n-glycolylneuraminic acid	Ge
 
*/
	
	/**
	 * 
	 * @param glycan Glycan to register, wurcs field should exist
	 * @throws GlytoucanAPIFailedException if the GlyTouCan API does not respond or response have been changed
	 */
	public static void registerGlycan (Glycan glycan) throws GlytoucanAPIFailedException {
		if (glycan.getWurcs() == null) return;
        // store the hash and update status 
		try {
	        String glyToucanId = GlytoucanUtil.getInstance().registerGlycan(glycan.getWurcs());
	        logger.info("Got glytoucan id after registering the glycan: " + glyToucanId);
	    
	        if (glyToucanId == null) {
	        	// error 
	        	glycan.setStatus(RegistrationStatus.ERROR);
	        	glycan.setError("Internal Server Error!");
	        } else if (glyToucanId.length() > 10) {
	            // this is new registration, hash returned
	            String glyToucanHash = glyToucanId;
	            glycan.setGlytoucanHash(glyToucanHash);
	            logger.info("got glytoucan hash, no accession number!");
	            glycan.setStatus(RegistrationStatus.NEWLY_SUBMITTED_FOR_REGISTRATION);
	        } else {
	            glycan.setGlytoucanID(glyToucanId);
	            glycan.setStatus(RegistrationStatus.NEWLY_REGISTERED);
	        }
		} catch (GlytoucanFailedException e) { 
			// error
			glycan.setStatus(RegistrationStatus.ERROR);
			glycan.setError (e.getMessage());
			glycan.setErrorJson(e.getErrorJson());
		} 
    }
	
	public static Double computeMassFromWurcs (String wurcs) throws Exception {
		WURCS2Parser t_wurcsparser = new WURCS2Parser();
        MassOptions massOptions = new MassOptions();
        massOptions.setDerivatization(MassOptions.NO_DERIVATIZATION);
        massOptions.setIsotope(MassOptions.ISOTOPE_MONO);
        massOptions.ION_CLOUD = new IonCloud();
        massOptions.NEUTRAL_EXCHANGES = new IonCloud();
        ResidueType m_residueFreeEnd = ResidueDictionary.findResidueType("freeEnd");
        massOptions.setReducingEndType(m_residueFreeEnd);
        org.eurocarbdb.application.glycanbuilder.Glycan glycanObject = t_wurcsparser.readGlycan(wurcs, massOptions);
        return computeMass(glycanObject);
	}
    
    public static Double computeMass (org.eurocarbdb.application.glycanbuilder.Glycan glycanObject) {
        if (glycanObject != null) {
            MassOptions massOptions = new MassOptions();
            massOptions.setDerivatization(MassOptions.NO_DERIVATIZATION);
            massOptions.setIsotope(MassOptions.ISOTOPE_MONO);
            massOptions.ION_CLOUD = new IonCloud();
            massOptions.NEUTRAL_EXCHANGES = new IonCloud();
            ResidueType m_residueFreeEnd = ResidueDictionary.findResidueType("freeEnd");
            massOptions.setReducingEndType(m_residueFreeEnd);
            glycanObject.setMassOptions(massOptions);
            return glycanObject.computeMass();
        } 
        return null;
    }
    
    public static void getWurcsAndGlytoucanID (Glycan glycan, Sugar sugar) throws GlycoVisitorException, GlytoucanAPIFailedException { 
        String wurcs = glycan.getWurcs();
        if (wurcs == null) {
            try {
                WURCSExporterGlycoCT exporter = new WURCSExporterGlycoCT();
                logger.debug("GlycoCT before WURS exporter: " + glycan.getGlycoCT());
                exporter.start(glycan.getGlycoCT());
                wurcs = exporter.getWURCS();
                // validate first
                WURCSValidator validator = new WURCSValidator();
                validator.start(wurcs);
                if (validator.getReport().hasError()) {
                    String errorMessage = "";
                    for (String error: validator.getReport().getErrors()) {
                        errorMessage += error + ", ";
                    }
                    errorMessage = errorMessage.substring(0, errorMessage.lastIndexOf(","));
                    throw new IllegalArgumentException ("WURCS conversion error. Reason " + errorMessage);
                } 
            } catch (WURCSException | SugarImporterException | GlycoVisitorException e) {
                logger.warn ("cannot convert sequence into Wurcs to check glytoucan", e);
                logger.info("Glycan sequence that failed:\n" + glycan.getGlycoCT().trim());
                String [] codes;
                if (sugar != null) {
                    // run the validator to get the detailed error messages
                    GlycoVisitorValidationForWURCS t_validationWURCS = new GlycoVisitorValidationForWURCS();
                    t_validationWURCS.start(sugar);
                    codes = t_validationWURCS.getErrors().toArray(new String[0]);
                } else {
                    codes = new String[] {"Sequence: " + glycan.getGlycoCT(), "Error Message: " + e.getMessage()};
                }
                throw new IllegalArgumentException ("WURCS conversion error. Reason " + String.join(",", codes));
            }
            glycan.setWurcs(wurcs);
        } 
        
        String glyToucanId = GlytoucanUtil.getInstance().getAccessionNumber(wurcs);
        if (glyToucanId != null) {
            glycan.setGlytoucanID(glyToucanId);
            glycan.setStatus(RegistrationStatus.ALREADY_IN_GLYTOUCAN);
        } 
    }
    
    public static String getSequenceFromGlytoucan (String glytoucanId) {
        try {
            String wurcsSequence = GlytoucanUtil.getInstance().retrieveGlycan(glytoucanId.trim());
            if (wurcsSequence == null) {
                // cannot be found in Glytoucan
                throw new DataNotFoundException("Glycan with accession number " + glytoucanId + " cannot be found");
            } 
            return wurcsSequence;           
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid Input: Glytoucan ID " + glytoucanId + " failed. Reason: " + e.getMessage());
        }
    }
    

    public static boolean isValidByonicComposition(String input) {
    	String pattern = "^(?:\\s*[A-Za-z]+\\s*\\(\\s*\\d+\\s*\\)\\s*)+$";
    	return input.matches(pattern);
    }
    
    public static String getWurcsComposition (String composition, CompositionType type, CompositionFormatDescriptor format) throws CompositionParseException {
    	if (format == null) {
    		throw new IllegalArgumentException("The definition of composition format is null");
    	}
    	CompositionFormat compositionFormat;
        try {
            compositionFormat = objectMapper.treeToValue(format.getDefinition(), CompositionFormat.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("The definition of composition format " + format.getName() + " cannot be read", e);
        }

        Map<org.glyspace.glytablemaker.composition.ResidueType, Integer> residues = new CompositionParser().parse(composition.trim(), compositionFormat);
        if (residues == null) {
            throw new CompositionParseException("Composition " + composition + " does not match the composition format " + format.getName());
        }

        String wurcs = SequenceUtils.toWurcs(residues, composition, type);
        return wurcs;
    }
    
    public static String getWurcsGlycanCode (String composition, CompositionType type, GlycanCodeFormatDescriptor format) throws CompositionParseException {
    	if (format == null) {
    		throw new IllegalArgumentException("The definition of composition format is null");
    	}
    	GlycanCodeFormat compositionFormat;
        try {
            compositionFormat = objectMapper.treeToValue(format.getDefinition(), GlycanCodeFormat.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("The definition of glycan code format " + format.getName() + " cannot be read", e);
        }

        final GlycanCodeParser parser = new GlycanCodeParser();
        Map<org.glyspace.glytablemaker.composition.ResidueType, Integer> residues = parser.parse(composition.trim(), compositionFormat);
        if (residues == null) {
            throw new CompositionParseException("Glycan code " + composition + " cannot be resolved with glycan code format " + format.getName());
        }

        String wurcs = SequenceUtils.toWurcs(residues, composition, type);
        return wurcs;
    }    

    
   /* public static Composition getWurcsCompositionFromByonic (String sequence) throws DictionaryException, CompositionParseException {
    	if (sequence != null) {
    		if (isValidByonicComposition(sequence)) {
	    		String[] monoWithCountList = sequence.split("\\)");
	    		String composition  = "";
	    		for (String monoWithCount: monoWithCountList) {
	    			monoWithCount = monoWithCount.trim();
	    			String mono = monoWithCount.substring(0, monoWithCount.indexOf("("));
	    			String count = monoWithCount.substring(monoWithCount.indexOf("(")+1);
	    			mono = mono.trim();
	    			count = count.trim();
	    			String mapped = byonicMapping.get(mono);
	    			composition += (mapped != null ? mapped : mono) + ":" + count + "|";
	    		}
	    		if (composition.endsWith("|"))
	    			composition = composition.substring(0, composition.length()-1);
	    		
	    		Composition compo = CompositionUtils.parse(composition);
	    		return compo;
    		}
    		else {
    			throw new CompositionParseException("The composition string is not valid: " + sequence);
    		}
    	}
    	
    	throw new CompositionParseException("The composition string is not valid: " + sequence);
    }
    
    public static Composition getWurcsCompositionFromCondensed (String sequence) throws DictionaryException, CompositionParseException {
    	if (sequence != null) {
    		
    		String composition  = "";
    		// split by numbers
    		String splitRE = "(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)";
    		String[] monoWithCountList = sequence.split(splitRE);
    		boolean number = false;
    		for (String item: monoWithCountList) {
    			if (number) {
    				composition += ":" + item + "|";
    				number = false;
    			} else {
    				if (singleLetterMapping.get(item) != null)
    					composition += singleLetterMapping.get(item);
    				else {
    					throw new CompositionParseException ("Unrecognized string " + item + " in the condenced sequence");
    				}
    				number = true;
    			}
    		}
    		
    		if (composition.endsWith("|"))
    			composition = composition.substring(0, composition.length()-1);
    		
    		Composition compo = CompositionUtils.parse(composition);
    		return compo;
    	}
    	
    	return null;
    }*/
    
    public static String getWurcsCompositionFromGlycoGenius (String sequence, CompositionType type) throws DictionaryException, CompositionParseException {
    	if (sequence != null) {
			// Split into prefix and suffix
	        String[] parts = sequence.split("\\+", 2);
	        sequence = parts[0];
	        String suffix = parts.length > 1 ? parts[1] : "";

	        String transformedSuffix = "";
			if (!suffix.isEmpty()) {
		        // Find all matches like 1(s), 1(p)
		        Pattern pattern = Pattern.compile("(\\d+)\\((\\w+)\\)");
		        Matcher matcher = pattern.matcher(suffix);
	
		        List<String> transformedParts = new ArrayList<>();
		        while (matcher.find()) {
		            String count = matcher.group(1);
		            String label = matcher.group(2);
		            transformedParts.add(glycoGeniusMapping.get(label) + ":" + count);
		        }
	
		        transformedSuffix  = String.join("|", transformedParts);
	        }
    		
    		String composition  = "";
    		// split by numbers
    		String splitRE = "(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)";
    		String[] monoWithCountList = sequence.split(splitRE);
    		boolean number = false;
    		for (String item: monoWithCountList) {
    			if (number) {
    				composition += ":" + item + "|";
    				number = false;
    			} else {
    				if (glycoGeniusMapping.get(item) != null)
    					composition += glycoGeniusMapping.get(item);
    				else {
    					throw new CompositionParseException ("Unrecognized string " + item + " in GlycoGenius sequence");
    				}
    				number = true;
    			}
    		}
    		
    		if (composition.endsWith("|") && transformedSuffix.isEmpty())
    			composition = composition.substring(0, composition.length()-1);
    		
    		composition += transformedSuffix;
    		
    		try {
            	Composition compo = CompositionUtils.parse(composition);
                String strWURCS = CompositionConverter.toWURCS(compo);  // DEFINED
                switch (type) {
                case BASE:
                	strWURCS = toUnknownForm(strWURCS);
                	break;
                case GLYGEN:
                	SugarToWURCSGraph t_s2w = new SugarToWURCSGraph();
        			try {
        				Sugar sugar = CompositionConverter.toSugar(compo);
        				for (GlycoNode node: sugar.getNodes()) {
        					if (node instanceof Monosaccharide) {
        						Monosaccharide m = ((Monosaccharide)node);
        						m.setRing(-1, -1);
        						m.setAnomer(Anomer.Unknown);
        					}
        				}
        				t_s2w.start(sugar);
        			} catch (WURCSExchangeException | GlycoconjugateException e) {
        				throw new ConversionException("Error in converting composition to Sugar object.", e);
        			}
        			try {
        				WURCSFactory factory = new WURCSFactory(t_s2w.getGraph());
        				strWURCS = factory.getWURCS();
        			} catch (WURCSException e) {
        				throw new ConversionException("Error in encoding the composition in WURCS.", e);
        			}
                	break;
                default:
                	break;
                }
                
                return strWURCS;
            } catch (Exception e) {
                throw new IllegalArgumentException("GlycoGenius Composition " + sequence + " (" + composition
                        + ") cannot be converted to WURCS: " + e.getMessage(), e);
            }
    	}
    	
    	return null;
    }
    
    public static String toWurcs(Map<org.glyspace.glytablemaker.composition.ResidueType, Integer> composition, String original, CompositionType type) {
        // WURCS composition string, e.g. Hex:5|HexNAc:3|S:1
        StringBuilder wurcsComposition = new StringBuilder();
        Map<org.glyspace.glytablemaker.composition.ResidueType, Integer> unsupported = new HashMap<>();
        for (Map.Entry<org.glyspace.glytablemaker.composition.ResidueType, Integer> e : composition.entrySet()) {
            if (wurcsComposition.length() > 0) {
                wurcsComposition.append("|");
            }
            wurcsComposition.append(e.getKey().getWurcsName()).append(":").append(e.getValue());
        }
        try {
        	Composition compo = CompositionUtils.parse(wurcsComposition.toString());
            String strWURCS = CompositionConverter.toWURCS(compo);  // DEFINED
            switch (type) {
            case BASE:
            	strWURCS = toUnknownForm(strWURCS);
            	break;
            case GLYGEN:
            	SugarToWURCSGraph t_s2w = new SugarToWURCSGraph();
    			try {
    				Sugar sugar = CompositionConverter.toSugar(compo);
    				for (GlycoNode node: sugar.getNodes()) {
    					if (node instanceof Monosaccharide) {
    						Monosaccharide m = ((Monosaccharide)node);
    						m.setRing(-1, -1);
    						m.setAnomer(Anomer.Unknown);
    					}
    				}
    				t_s2w.start(sugar);
    			} catch (WURCSExchangeException | GlycoconjugateException e) {
    				throw new ConversionException("Error in converting composition to Sugar object.", e);
    			}
    			try {
    				WURCSFactory factory = new WURCSFactory(t_s2w.getGraph());
    				strWURCS = factory.getWURCS();
    			} catch (WURCSException e) {
    				throw new ConversionException("Error in encoding the composition in WURCS.", e);
    			}
            	break;
            default:
            	break;
            }
            
            return strWURCS;
        } catch (Exception e) {
            throw new IllegalArgumentException("Composition " + original + " (" + wurcsComposition
                    + ") cannot be converted to WURCS: " + e.getMessage(), e);
        }
    }
    
    public static String toUnknownForm(String strWURCS) throws WURCSException {

		WURCSFactory factory = new WURCSFactory(strWURCS);
		WURCSArray array = factory.getArray();

		// copy array without UniqueRES
		WURCSArray arrayNew = new WURCSArray(
				array.getVersion(),
				array.getUniqueRESCount(),
				array.getRESCount(),
				array.getLINCount(),
				array.isComposition()
			);
		for (RES res : array.getRESs())
			arrayNew.addRES(res);
		for ( LIN lin : array.getLINs() )
			arrayNew.addLIN(lin);

		// add UniqueRES converted to unknown form
		WURCSSubsumptionConverter converter = new WURCSSubsumptionConverter();
		for (UniqueRES ures : array.getUniqueRESs()) {
			MS ms = converter.convertAnomericCarbonToUncertain(ures);
			UniqueRES uresNew = new UniqueRES(ures.getUniqueRESID(), ms);
			arrayNew.addUniqueRES(uresNew);
		}

		// back to WURCS
		WURCSFactory factoryNew = new WURCSFactory(arrayNew);
		return factoryNew.getWURCS();
	}
    
    public static void addCompositionInformation (Glycan glycan) {
    	String output = "";
    	SugarImporterGlycoCTCondensed importer = new SugarImporterGlycoCTCondensed();
		try {
			Sugar sugar = null;
			if (glycan.getWurcs() != null && !glycan.getWurcs().isEmpty()) {
				sugar = GlytoucanUtil.getSugarFromWURCS(glycan.getWurcs());
			}
			else if (glycan.getGlycoCT() != null && !glycan.getGlycoCT().isEmpty()) {
				sugar = importer.parse(glycan.getGlycoCT());
			}
			if (sugar != null) {
				LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
				boolean match = GlycanCompositionCountOperator.matchAndCountComposition(sugar, queryList, counts);
				if (match) {
					for (String component : counts.keySet()) {
						int count = counts.get(component);
						if (count == 0)  // no need to report
							continue;
						output += component +"("+ counts.get(component) + ")";
					}
					//output += " % " + glycan.getMass();
					glycan.setByonicString(output);
					
					output = "";
					for (String component : counts.keySet()) {
						int count = counts.get(component);
						if (count == 0)  // no need to report
							continue;
						String letter = singleLetterExportMapping.get(component);
						if (letter == null) {
							logger.warn("Cannot generate condensed string for sequence " +  glycan.getWurcs() + " . There is no mapping for " + component);
						}
						output += letter + counts.get(component);
					}
					glycan.setCondensedString(output);
					
				} else {
					logger.warn("Cannot generate composition strings for sequence " +  glycan.getWurcs() + ". Reason: did not find a match for each component of the glycan with defined compositions in the system");
				}
			}
		} catch (GlycanFilterException | IOException | SugarImporterException e) {
			logger.warn("Cannot generate conmposition string for sequence " +  glycan.getWurcs() + ". Reason:" + e.getMessage());
		}
    }
    
    public static String generateByonicString (Glycan glycan) {
    	String output = "";
    	SugarImporterGlycoCTCondensed importer = new SugarImporterGlycoCTCondensed();
		try {
			Sugar sugar = null;
			if (glycan.getWurcs() != null && !glycan.getWurcs().isEmpty()) {
				sugar = GlytoucanUtil.getSugarFromWURCS(glycan.getWurcs());
			}
			else if (glycan.getGlycoCT() != null && !glycan.getGlycoCT().isEmpty()) {
				sugar = importer.parse(glycan.getGlycoCT());
			}
			if (sugar != null) {
				LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
				boolean match = GlycanCompositionCountOperator.matchAndCountComposition(sugar, queryList, counts);
				if (match) {
					for (String component : counts.keySet()) {
						int count = counts.get(component);
						if (count == 0)  // no need to report
							continue;
						output += component +"("+ counts.get(component) + ")";
					}
					//output += " % " + glycan.getMass();
				} else {
					logger.warn("Cannot generate byonic string for sequence " +  glycan.getWurcs() + ". Reason: no matches with the given compositions");
				}
			}
		} catch (GlycanFilterException | IOException | SugarImporterException e) {
			logger.warn("Cannot generate byonic string for sequence " +  glycan.getWurcs() + ". Reason:" + e.getMessage());
		}
		return output;
    	
    }
    
    public static String generateCondensedString (Glycan glycan) {
    	String output = "";
    	SugarImporterGlycoCTCondensed importer = new SugarImporterGlycoCTCondensed();
		try {
			Sugar sugar = null;
			if (glycan.getWurcs() != null && !glycan.getWurcs().isEmpty()) {
				sugar = GlytoucanUtil.getSugarFromWURCS(glycan.getWurcs());
			}
			else if (glycan.getGlycoCT() != null && !glycan.getGlycoCT().isEmpty()) {
				sugar = importer.parse(glycan.getGlycoCT());
			}
			if (sugar != null) {
				LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
				boolean match = GlycanCompositionCountOperator.matchAndCountComposition(sugar, queryList, counts);
				if (match) {
					for (String component : counts.keySet()) {
						int count = counts.get(component);
						if (count == 0)  // no need to report
							continue;
						String letter = singleLetterExportMapping.get(component);
						if (letter == null) {
							logger.warn("Cannot generate condensed string for sequence " +  glycan.getWurcs() + " . There is no mapping for " + component);
							return "";
						}
						output += letter + counts.get(component);
					}
				} else {
					logger.warn("Cannot generate condensed string for sequence " +  glycan.getWurcs() + ". Reason: no matches with the given compositions");
				}
			}
		} catch (GlycanFilterException | IOException | SugarImporterException e) {
			logger.warn("Cannot generate condensed string for sequence " +  glycan.getWurcs() + " .Reason:" + e.getMessage());
		}
		return output;
    	
    }
    
    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e); // SHA-256 is always available on the JVM, this never actually happens
        }
    }

    
    public static void main(String[] args) {	
		String sequence = "RES\n" +
				"1b:b-dglc-HEX-1:5\n" +
				"2s:n-acetyl\n" +
				"3b:b-dglc-HEX-1:5\n" +
				"4s:n-acetyl\n" +
				"5b:b-dman-HEX-1:5\n" +
				"6b:a-dman-HEX-1:5\n" +
				"7b:b-dglc-HEX-1:5\n" +
				"8s:n-acetyl\n" +
				"9b:b-dgal-HEX-1:5\n" +
				"10s:n-acetyl\n" +
				"11s:sulfate\n" +
				"12b:a-dman-HEX-1:5\n" +
				"13b:b-dglc-HEX-1:5\n" +
				"14s:n-acetyl\n" +
				"15b:b-dgal-HEX-1:5\n" +
				"LIN\n" +
				"1:1d(2+1)2n\n" +
				"2:1o(4+1)3d\n" +
				"3:3d(2+1)4n\n" +
				"4:3o(4+1)5d\n" +
				"5:5o(3+1)6d\n" +
				"6:6o(2+1)7d\n" +
				"7:7d(2+1)8n\n" +
				"8:7o(4+1)9d\n" +
				"9:9d(2+1)10n\n" +
				"10:9o(4+1)11n\n" +
				"11:5o(6+1)12d\n" +
				"12:12o(2+1)13d\n" +
				"13:13d(2+1)14n\n" +
				"14:13o(4+1)15d\n";
               
		SugarImporterGlycoCTCondensed importer = new SugarImporterGlycoCTCondensed();
		try {
			Sugar sugar = importer.parse(sequence);
			LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
			boolean match = GlycanCompositionCountOperator.matchAndCountComposition(sugar, queryList, counts);
			if (match) {
				for (String queryItem : counts.keySet()) {
					System.out.println(queryItem + "(" + counts.get(queryItem) + ")");
					
				}
			} else System.out.println("Not matched");
		} catch (SugarImporterException | GlycanFilterException e) {
			e.printStackTrace();
		}

		Map<org.glyspace.glytablemaker.composition.ResidueType, Integer> residueMap = new HashMap<>();
		residueMap.put(org.glyspace.glytablemaker.composition.ResidueType.HEX, 2);
		residueMap.put(org.glyspace.glytablemaker.composition.ResidueType.HEXNAC, 3);
		residueMap.put(org.glyspace.glytablemaker.composition.ResidueType.NEUAC, 1);
		residueMap.put(org.glyspace.glytablemaker.composition.ResidueType.PME, 2);
		System.out.println ("Converted WURCS for composition: " + SequenceUtils.toWurcs(residueMap, "H2N3SmP", CompositionType.GLYGEN));
	}
    
}
