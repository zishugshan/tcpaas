# Run this in a terminal to tunnel TCP to P-CSCF:
# Then run IMS adapter with TCP transport (SSH only forwards TCP)
ssh -L 15060:10.109.255.218:5060 cdot@192.168.190.16
