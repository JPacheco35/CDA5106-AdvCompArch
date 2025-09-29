// John Pacheco
// Machine Problem #2 - Branch Prediction
// CDA 5106
// Fall 2024

public class sim
{
	public static void main(String[] args)
	{
		// always parsed first, the following arguments depend on this value
		String branchPredictorType = args[0];

		// parse remaining arguments in accordance with branchPredictorType
		switch (branchPredictorType)
		{
			// Smith Branch Predictor
			case "smith":
			{
				// how many bits counter will use
				int numCounterBits = Integer.parseInt(args[1]);

				// path of trace file to read from
				String traceFile = args[2];

				// DEBUG: LOG PARSED ARGUMENTS
//				System.out.println("SMITH BRANCH");
//				System.out.println("branchPredictorType = " + branchPredictorType);
//				System.out.println("numCounterBits = " + numCounterBits);
//				System.out.println("traceFile = " + traceFile);

				// run smith predictor here
				new Smith(numCounterBits, traceFile);
				break;
			}


			// GShare Branch Predictor
			case "gshare":
			{
				// number of bits used for the PC
				int numPCBits = Integer.parseInt(args[1]);

				// number of bits used for the Global Branch History Register
				int numGlobalHistRegBits = Integer.parseInt(args[2]);

				// path of trace file to read from
				String traceFile = args[3];

				// DEBUG: LOG PARSED ARGUMENTS
//				System.out.println("GSHARE BRANCH");
//				System.out.println("branchPredictorType = " + branchPredictorType);
//				System.out.println("numPCBits = " + numPCBits);
//				System.out.println("numGlobalHistRegBits = " + numGlobalHistRegBits);
//				System.out.println("traceFile = " + traceFile);

				// run gshare predictor here
				new GShare(numPCBits, numGlobalHistRegBits, traceFile);
				break;
			}


			// Bimodal Branch Predictor
			case "bimodal":
			{
				// number of bits used for the PC
				int numPCBits = Integer.parseInt(args[1]);

				// path of trace file to read from
				String traceFile = args[2];

				// DEBUG: LOG PARSED ARGUMENTS
//				System.out.println("BIMODAL BRANCH");
//				System.out.println("branchPredictorType = " + branchPredictorType);
//				System.out.println("numPCBits = " + numPCBits);
//				System.out.println("traceFile = " + traceFile);

				// run bimodal predictor here
				new Bimodal(numPCBits, traceFile);
				break;
			}


			// Hybrid Branch Predictor (GShare + Bimodal)
			case "hybrid":
			{
				// number of PC bits for the chooser table
				int numChooserTablePCBits = Integer.parseInt(args[1]);

				// number of PC bits for GShare predictor
				int numGSharePCBits = Integer.parseInt(args[2]);

				// number of bits used for the Global Branch History Register
				int numGShareGlobalHistRegBits = Integer.parseInt(args[3]);

				// number of bits used for the Global Branch History Register
				int numBimodalPCBits = Integer.parseInt(args[4]);

				// path of trace file to read from
				String traceFile = args[5];

				// DEBUG: LOG PARSED ARGUMENTS
//				System.out.println("Hybrid BRANCH");
//				System.out.println("branchPredictorType = " + branchPredictorType);
//				System.out.println("numChooserTablePCBits = " + numChooserTablePCBits);
//				System.out.println("numGSharePCBits = " + numGSharePCBits);
//				System.out.println("numGShareGlobalHistRegBits = " + numGShareGlobalHistRegBits);
//				System.out.println("numChooserTablePCBits = " + numChooserTablePCBits);
//				System.out.println("numBimodalPCBits = " + numBimodalPCBits);
//				System.out.println("traceFile = " + traceFile);

				// run hybrid predictor here
				new Hybrid(numChooserTablePCBits, numGSharePCBits, numGShareGlobalHistRegBits, numBimodalPCBits, traceFile);
				break;

			}

			// If we reach here, invalid branch type was entered --> terminate program
			default:
			{
				System.err.println("Error: invalid argument for branch predictor");
				System.exit(-1);
			}
		}
	}
}