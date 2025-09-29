import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

class Smith
{
    public Smith(int numCounterBits, String traceFile)
    {
        // total number of predictions made // total number of INCORRECT predictions
        int numPredicts = 0, numIncorrect = 0;

        // 2^n-1, the threshold value and starting value for the counter (halfway from 0 - 2^n)
        int midVal = (int) Math.pow(2,numCounterBits - 1);

        // threshold value for T/NT predictionfor is 2^n-1, where n = numCounterBits / counter also starts at this value
        int thresholdVal = midVal, counter = midVal;

        // counter max value is 2 ^ n - 1
        int maxCounterVal = (1 << numCounterBits) - 1;

        // DEBUG: LOG PREDICTOR PARAMS
//        System.out.println("midVal = " + "midVal);
//        System.out.println("thresholdVal = " + thresholdVal);
//        System.out.println("maxCounterVal = " + maxCounterVal);

        // values to be read in from the trace file in format <ADDRESS> <OUTCOME>
        String address, outcome;

        // prediction made by the predictor
        String prediction;

        // read the trace file
        try (Scanner fileReader = new Scanner(new File(traceFile)))
        {
            // loop for each line in the txt file
			while (fileReader.hasNext())
            {
                // read address + outcome
                address = fileReader.next();
                outcome = fileReader.next();

                // Case: counter below threshold --> NOT TAKEN prediction
                if (counter < thresholdVal) { prediction = "n"; }

                // Case: counter above/equal threshold --> TAKEN prediction
                else { prediction = "t"; }

                // check if prediction was correct, +1 to numIncorrect if wrong
                if (prediction.compareTo(outcome) != 0) { numIncorrect++; }

                // actual outcome is taken --> +1 to counter, set counter to maxCounterVal if overflow
                if(outcome.equals("t"))
                {
                    counter++;
                    if(counter > maxCounterVal) { counter = maxCounterVal; }
                }

                // actual outcome is not taken --> 11 to counter, set counter to 0 if underflow
                if(outcome.equals("n"))
                {
                    counter--;
                    if(counter < 0) { counter = 0; }
                }

                // +1 to number of predictions
                numPredicts++;

                // DEBUG: LOG PREDICTION RESULTS
//                System.out.println("Prediction #" + (numPredicts+1));
//                System.out.println("address = " + address);
//                System.out.println("outcome = " + outcome);
//                System.out.println("prediction = " + prediction);
//                System.out.println("counter = " + counter);
			}
		}
        catch (FileNotFoundException e)
        {
			System.out.println("Error: file not found");
			System.exit(-1);
        }

        // OUTPUT RESULTS OF SIMULATION
        System.out.println("COMMAND");
        System.out.println("./sim smith " + numCounterBits + " " + traceFile);
        System.out.println("OUTPUT");
        System.out.println("number of predictions:\t\t" + numPredicts);
        System.out.println("number of mispredictions:\t" + numIncorrect);
        System.out.println("misprediction rate:\t\t" + String.format("%.2f", (Math.round((float)numIncorrect / numPredicts * 10000) / 100.0)) + "%");
        System.out.println("FINAL COUNTER CONTENT:\t\t" + counter);
    }
}